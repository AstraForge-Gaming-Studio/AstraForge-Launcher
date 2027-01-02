package com.movtery.petlib

import com.movtery.petlib.engine.AnimFrame
import com.movtery.petlib.engine.Vec3
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

/**
 * App-open scene: walk in, wave hello, look around, notice the missing button,
 * take it out of the pocket, put it in place, then act a bit embarrassed.
 */
class PetIntro(halfWidthNdc: Float) : PetScene {

    private val half = halfWidthNdc.coerceIn(0.08f, 0.9f)
    private val enterX = 1f + half * 1.5f
    private val unitsPerNdc = 8f / half
    private var stride = 0f

    override var clock = 0f
        private set
    override var offsetX = enterX
        private set
    override var yaw = -SIDE
        private set
    override var visible = false
        private set
    override var finished = false
        private set

    override fun advance(deltaSeconds: Float) {
        clock = min(clock + deltaSeconds.coerceIn(0f, 0.1f), END)
        visible = clock >= T_IN
        val previous = offsetX
        val p = span(T_IN, T_ARRIVE)
        // Ease out so the last steps slow down.
        offsetX = enterX * (1f - p) * (1f - p * 0.35f) * (if (p >= 1f) 0f else 1f)
        stride += abs(offsetX - previous) * unitsPerNdc / 26f * TAU
        yaw = -SIDE * (1f - smooth(span(T_ARRIVE - 0.2f, T_ARRIVE + 0.3f)))
        finished = clock >= END
    }

    override fun pose(idle: AnimFrame): AnimFrame {
        val t = clock
        val weight = 1f - smooth(span(END - 0.6f, END))
        var head = Vec3.ZERO
        var bodyX = 0f
        var leftArm = Vec3(0f, 0f, -0.06f)
        var rightArm = Vec3(0f, 0f, 0.06f)
        var leftLeg = Vec3.ZERO
        var rightLeg = Vec3.ZERO

        if (t < T_ARRIVE) {
            val swing = sin(stride)
            leftLeg = Vec3(swing * 0.62f, 0f, 0f)
            rightLeg = Vec3(-swing * 0.62f, 0f, 0f)
            leftArm = Vec3(-swing * 0.55f, 0f, -0.06f)
            rightArm = Vec3(swing * 0.55f, 0f, 0.06f)
        }
        // Wave hello.
        val wave = bell(span(3.7f, 5.4f), 0.2f)
        rightArm += Vec3(0f, 0f, wave * (2.5f + sin(t * 12f) * 0.35f))
        head += Vec3(0f, 0f, 0.14f * wave)
        // Happy look to both sides.
        val look = bell(span(5.5f, 7.4f), 0.25f)
        head += Vec3(0.02f * look, sin(span(5.5f, 7.4f) * TAU) * 0.6f * look, 0f)
        // Notice something is missing: look down, then shake the head.
        val notice = bell(span(7.5f, 9.2f), 0.2f)
        head += Vec3(0.5f * notice, sin(t * 7f) * 0.25f * notice, 0f)
        // Dig in the pocket.
        val pocket = bell(span(9.2f, 10.5f), 0.25f)
        rightArm += Vec3((0.35f + sin(t * 18f) * 0.18f) * pocket, 0f, 0.22f * pocket)
        head += Vec3(0.3f * pocket, -0.35f * pocket, 0f)
        // Hold the button up so the player can see it.
        val hold = bell(span(10.2f, 11.3f), 0.3f)
        leftArm += Vec3(1.35f * hold, 0f, 0f)
        rightArm += Vec3(1.35f * hold, 0f, 0f)
        head += Vec3(0.18f * hold, 0f, 0f)
        // Crouch down and press it into its slot.
        val place = smooth(span(11.0f, 11.5f)) - smooth(span(12.1f, 12.6f))
        val press = bell(span(11.7f, 12.1f), 0.5f)
        bodyX = 0.38f * place
        leftArm += Vec3((0.65f + 0.2f * press) * place, 0f, 0f)
        rightArm += Vec3((0.65f + 0.2f * press) * place, 0f, 0f)
        leftLeg += Vec3(0.55f * place, 0f, 0f)
        rightLeg += Vec3(-0.55f * place, 0f, 0f)
        head += Vec3(0.28f * place, 0f, 0f)
        // Embarrassed: scratch the back of the head.
        val shy = bell(span(12.8f, 14.8f), 0.2f)
        rightArm += Vec3(-0.25f * shy, 0f, (2.65f + sin(t * 14f) * 0.12f) * shy)
        head += Vec3(0.16f * shy, 0f, -0.2f * shy)

        val breath = sin(t * 2.6f) * 0.025f
        head += Vec3(breath, 0f, 0f)

        return AnimFrame(
            bodyRot = mix(idle.bodyRot, Vec3(bodyX, 0f, 0f), weight),
            headRot = mix(idle.headRot, head, weight),
            arms = arrayOf(mix(idle.arms[0], leftArm, weight), mix(idle.arms[1], rightArm, weight)),
            legs = arrayOf(mix(idle.legs[0], leftLeg, weight), mix(idle.legs[1], rightLeg, weight)),
            bodyPos = idle.bodyPos * (1f - weight),
            headPos = idle.headPos * (1f - weight),
            capeX = idle.capeX,
            capeZ = idle.capeZ,
            armOffsets = Array(2) { idle.armOffsets[it]?.times(1f - weight) },
            legOffsets = Array(2) { idle.legOffsets[it]?.times(1f - weight) },
            capeOffset = idle.capeOffset,
            rootOffset = idle.rootOffset * (1f - weight),
            rootRot = idle.rootRot * (1f - weight),
            rootScale = idle.rootScale,
        )
    }

    private fun span(from: Float, to: Float) = ((clock - from) / (to - from)).coerceIn(0f, 1f)
    private fun smooth(p: Float) = p * p * (3f - 2f * p)
    private fun bell(p: Float, ramp: Float) = smooth((min(p, 1f - p) / ramp).coerceIn(0f, 1f))
    private fun mix(a: Vec3, b: Vec3, t: Float) =
        Vec3(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z + (b.z - a.z) * t)

    private companion object {
        val TAU = (2.0 * PI).toFloat()
        val SIDE = (PI / 2.0).toFloat()
        const val T_IN = 1.3f
        const val T_ARRIVE = 3.5f
        const val END = 15.4f
    }
}
