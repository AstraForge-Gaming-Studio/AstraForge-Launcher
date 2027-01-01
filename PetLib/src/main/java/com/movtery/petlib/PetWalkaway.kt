package com.movtery.petlib

import com.movtery.petlib.engine.AnimFrame
import com.movtery.petlib.engine.Vec3
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * "Annoyed player walks away" scene: stomp -> turn right -> walk off screen -> peek from
 * the edge -> walk back with a side-eye and a yawn -> settle.
 *
 * Pure time-driven logic: call [advance] once per frame, then read [offsetX], [yaw],
 * [visible] and [pose]. [halfWidthNdc] is half of the model's on-screen width in NDC
 * (the view is 2 units wide), so the exit and peek positions fit any view size or zoom.
 */
class PetWalkaway(halfWidthNdc: Float) : PetScene {

    enum class Cue { Leave, Yawn }

    private val half = halfWidthNdc.coerceIn(0.08f, 0.9f)

    /** Model units (a player is 32 tall and 16 wide) covered by one NDC unit. */
    private val unitsPerNdc = 8f / half
    private val exitX = 1f + half * 1.5f
    private val peekX = 1f + half * 0.45f
    private val restX = exitX * 0.45f

    private var time = 0f

    /** Seconds since the scene started. */
    override val clock: Float get() = time
    private var cue: Cue? = null

    /** Horizontal screen offset in NDC, 0 = home position. */
    override var offsetX = 0f
        private set

    /** Body yaw in radians, 0 = facing the user. */
    override var yaw = 0f
        private set

    override var visible = true
        private set

    override var finished = false
        private set

    private var stride = 0f
    private var walk = 0f

    override fun advance(deltaSeconds: Float) {
        val before = time
        time = min(time + deltaSeconds.coerceIn(0f, 0.1f), END)
        if (before < T_TURN && time >= T_TURN) cue = Cue.Leave
        if (before < T_YAWN && time >= T_YAWN) cue = Cue.Yawn
        val previousX = offsetX
        val wasVisible = visible
        place()
        // Legs are driven by distance actually travelled, so the feet do not skate.
        val walking = time in T_LEAVE..T_AWAY || time in T_BACK..T_YAWN || time in T_RESUME..T_HOME
        if (walking && wasVisible && visible) {
            stride += abs(offsetX - previousX) * unitsPerNdc / CYCLE_UNITS * TAU
        }
        walk = approach(walk, if (walking) 1f else 0f, deltaSeconds * 6f)
        finished = time >= END
    }

    /** Returns a sound cue once, when its moment is reached. */
    fun takeCue(): Cue? = cue.also { cue = null }

    private fun place() {
        visible = !(time >= T_AWAY && time < T_PEEK) && !(time >= T_GONE && time < T_BACK)
        offsetX = when {
            time < T_LEAVE -> 0f
            time < T_AWAY -> exitX * easeIn(span(T_LEAVE, T_AWAY))
            time < T_PEEK -> exitX
            time < T_BACK -> lerp(exitX, peekX, peekAmount())
            time < T_YAWN -> lerp(exitX, restX, span(T_BACK, T_YAWN))
            time < T_RESUME -> restX
            time < T_HOME -> restX * (1f - easeOut(span(T_RESUME, T_HOME)))
            else -> 0f
        }
        yaw = RIGHT_YAW * when {
            time < T_TURN -> 0f
            time < T_PEEK -> smooth(span(T_TURN, T_LEAVE))
            time < T_BACK -> 0f
            time < T_YAWN -> -1f
            time < T_RESUME -> lerp(-1f, -0.05f, smooth(span(T_YAWN, T_YAWN + 0.4f)))
            time < T_HOME -> lerp(-0.05f, -1f, smooth(span(T_RESUME, T_RESUME + 0.3f)))
            else -> lerp(-1f, 0f, smooth(span(T_HOME, T_HOME + 0.45f)))
        }
    }

    /** 0 = hidden, 1 = fully peeking: a shy first look, duck back, then a longer one. */
    private fun peekAmount(): Float {
        val first = 0.6f * smooth(span(T_PEEK, T_PEEK + 0.35f)) *
            (1f - smooth(span(T_PEEK + 0.55f, T_PEEK + 0.8f)))
        val second = smooth(span(T_PEEK + 1f, T_PEEK + 1.55f)) * (1f - smooth(span(T_DUCK, T_GONE)))
        return first + second
    }

    /** Blends the scene pose over the host's [idle] pose. */
    override fun pose(idle: AnimFrame): AnimFrame {
        val weight = smooth((time / 0.25f).coerceIn(0f, 1f)) * (1f - smooth(span(END - 0.5f, END)))

        var headX = 0f
        var headY = 0f
        var headZ = 0f
        var bodyX = 0f
        var roll = 0f
        val swing = sin(stride) * walk
        var leftLeg = Vec3(swing * 0.62f, 0f, 0f)
        var rightLeg = Vec3(-swing * 0.62f, 0f, 0f)
        var leftArm = Vec3(-swing * 0.55f, 0f, -0.06f)
        var rightArm = Vec3(swing * 0.55f, 0f, 0.06f)

        when {
            time < T_TURN -> {
                // Glare, shake the head, stomp once, fists slightly out.
                val p = span(0f, T_TURN)
                val shake = sin(p * TAU * 2f) * sin(p * PI.toFloat())
                headX = 0.2f
                headY = shake * 0.4f
                rightLeg = Vec3(-bell(span(0.55f, 0.95f)) * 0.7f, 0f, 0f)
                leftArm = Vec3(0.15f, 0f, -0.3f)
                rightArm = Vec3(0.15f, 0f, 0.3f)
            }
            time < T_PEEK -> {
                // Still sulking: one look back over the shoulder before leaving.
                val look = bell(span(T_LEAVE + 0.25f, T_LEAVE + 1.15f), 0.35f)
                headX = 0.16f - 0.06f * look
                headY = -yaw * 0.75f * look
            }
            time < T_BACK -> {
                // Lean in from the edge: head first, then a quick look up and down.
                val lean = peekAmount()
                roll = PEEK_ROLL * lean
                headZ = 0.12f * lean
                headX = sin(span(T_PEEK + 1.6f, T_DUCK) * TAU) * 0.14f
                leftArm = Vec3.ZERO
                rightArm = Vec3.ZERO
            }
            time < T_YAWN -> {
                // Side-eye: body walks left while the face stays half on the user.
                headY = -yaw * 0.7f
                headX = 0.14f
                headZ = -0.16f
                bodyX = 0.06f
            }
            time < T_RESUME -> {
                // Yawn with a hand over the mouth and the other arm stretching out.
                val open = bell(span(T_YAWN + 0.15f, T_RESUME - 0.1f), 0.3f)
                headX = -0.38f * open
                headZ = 0.08f * open
                bodyX = -0.08f * open
                rightArm = Vec3(HAND_X * open, 0f, HAND_Z * open)
                leftArm = Vec3(0.2f * open, 0f, -1.15f * open)
            }
            else -> {
                // Walk home tired, then one last unimpressed glance.
                val glance = bell(span(T_HOME + 0.35f, END), 0.3f)
                headY = -yaw * 0.6f + 0.35f * glance
                headX = 0.12f
                headZ = -0.18f * glance
            }
        }

        // Breathing while standing, a slight weight shift while walking.
        val breath = sin(time * 2.6f) * (1f - walk)
        headX += breath * 0.025f + abs(cos(stride)) * 0.04f * walk
        headZ += sin(stride) * 0.035f * walk
        leftArm += Vec3(0f, 0f, -0.025f * breath)
        rightArm += Vec3(0f, 0f, 0.025f * breath)

        // Turning on the spot takes small steps instead of rotating like a statue.
        val turnIn = bell(span(T_TURN, T_LEAVE))
        val turnOut = bell(span(T_HOME, T_HOME + 0.45f))
        leftLeg += Vec3(-0.3f * turnIn - 0.25f * turnOut, 0f, 0f)
        rightLeg += Vec3(0.2f * turnIn + 0.2f * turnOut, 0f, 0f)

        val lift = 12f * (1f - cos(swing * 0.62f))
        return AnimFrame(
            bodyRot = mix(idle.bodyRot, Vec3(bodyX, 0f, 0f), weight),
            headRot = mix(idle.headRot, Vec3(headX, headY, headZ), weight),
            arms = arrayOf(mix(idle.arms[0], leftArm, weight), mix(idle.arms[1], rightArm, weight)),
            legs = arrayOf(mix(idle.legs[0], leftLeg, weight), mix(idle.legs[1], rightLeg, weight)),
            bodyPos = idle.bodyPos * (1f - weight),
            headPos = idle.headPos * (1f - weight),
            capeX = lerp(idle.capeX, PI.toFloat() * 0.06f + walk * 0.35f, weight),
            capeZ = idle.capeZ,
            armOffsets = Array(2) { idle.armOffsets[it]?.times(1f - weight) },
            legOffsets = Array(2) { idle.legOffsets[it]?.times(1f - weight) },
            capeOffset = idle.capeOffset,
            rootOffset = mix(idle.rootOffset, Vec3(0f, -lift, 0f), weight),
            rootRot = mix(idle.rootRot, Vec3(0f, 0f, roll), weight),
            rootScale = idle.rootScale,
        )
    }

    private fun span(from: Float, to: Float) = ((time - from) / (to - from)).coerceIn(0f, 1f)

    private fun approach(value: Float, target: Float, step: Float) =
        if (value < target) min(value + step, target) else maxOf(value - step, target)

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    private fun mix(a: Vec3, b: Vec3, t: Float) = Vec3(lerp(a.x, b.x, t), lerp(a.y, b.y, t), lerp(a.z, b.z, t))

    private fun smooth(p: Float) = p * p * (3f - 2f * p)

    private fun easeIn(p: Float) = if (p < 0.25f) p * p / 0.4375f else (p - 0.125f) / 0.875f

    private fun easeOut(p: Float) = 1f - easeIn(1f - p)

    /** 0 -> 1 -> 0 with soft ramps of [ramp] at each end. */
    private fun bell(p: Float, ramp: Float = 0.5f) =
        smooth((min(p, 1f - p) / ramp).coerceIn(0f, 1f))

    companion object {
        private val TAU = (2.0 * PI).toFloat()

        /** Yaw that turns the face toward the right edge of the screen. */
        private val RIGHT_YAW = (PI / 2.0).toFloat()

        /** Root roll that tips the head into the screen while peeking. */
        private const val PEEK_ROLL = -0.42f
        private const val HAND_X = 1.85f
        private const val HAND_Z = -0.55f

        /** Ground covered by one full two-step walk cycle, in model units. */
        private const val CYCLE_UNITS = 26f

        private const val T_TURN = 1.1f
        private const val T_LEAVE = 1.45f
        private const val T_AWAY = 3.25f
        private const val T_PEEK = 5.45f
        private const val T_DUCK = 7.25f
        private const val T_GONE = 7.65f
        private const val T_BACK = 8.25f
        private const val T_YAWN = 9.75f
        private const val T_RESUME = 11.75f
        private const val T_HOME = 12.85f
        private const val END = 14.2f
    }
}
