package com.mio.skin

import kotlin.math.cos
import kotlin.math.sin

/**
 * A living idle pose rather than a walking loop.
 *
 * ZL2's pet preview combines a quiet base loop with occasional one-shot
 * gestures and a smoothly interpolated transition back to that loop. This
 * procedural version keeps the same feel on the launcher's existing box
 * model: breathing and small head/cape movement are continuous, while a
 * deterministic random scheduler occasionally plays a look, stretch, wave,
 * or weight-shift gesture. The envelope is zero at both ends, so gestures do
 * not snap the model back to its rest pose.
 */
class IdleAnimation : PlayerAnimation() {

    private enum class Gesture { NONE, LOOK, STRETCH, WAVE, SHIFT }

    // A fixed seed makes the ambient sequence reproducible in tests and after
    // recreating a viewer, while still avoiding the same gesture every cycle.
    private val random = kotlin.random.Random(0x5eed1234L)
    private var nextGestureAt = FIRST_GESTURE_DELAY
    private var gestureStartedAt = -1f
    private var gestureDuration = 0f
    private var gesture = Gesture.NONE
    private var lastGesture = Gesture.NONE
    private var gestureDirection = 1

    override fun animate(player: PlayerModel, delta: Float) {
        // Idle owns the complete pose. Resetting here also makes switching from
        // walking to idle safe even if a caller reuses an existing model.
        player.resetJoints()

        val t = progress
        if (gesture == Gesture.NONE && t >= nextGestureAt) startGesture(t)

        var gestureWeight = 0f
        var gesturePhase = 0f
        if (gesture != Gesture.NONE) {
            gesturePhase = (t - gestureStartedAt) / gestureDuration
            if (gesturePhase >= 1f) {
                gesture = Gesture.NONE
            } else {
                val envelope = sin(gesturePhase * PI)
                gestureWeight = envelope * envelope
            }
        }

        // Continuous, very small movements keep the model alive between
        // gestures without giving it a walking/running gait.
        val breath = sin(t * 1.7f)
        player.rootY = breath * 0.06f
        player.rootRotationZ = sin(t * 0.43f) * 0.006f
        player.body.rotationX = breath * 0.012f
        player.body.rotationY = sin(t * 0.31f) * 0.018f

        player.head.rotationX = sin(t * 0.37f) * 0.045f
        player.head.rotationY = sin(t * 0.23f) * 0.18f + sin(t * 0.07f) * 0.06f
        player.head.rotationZ = sin(t * 0.19f) * 0.025f

        val armTime = t * 2f
        val basicArmRotationZ = PI * 0.02f
        player.leftArm.rotationX = sin(t * 0.8f) * 0.025f
        player.rightArm.rotationX = sin(t * 0.8f + PI) * 0.025f
        player.leftArm.rotationZ = cos(armTime) * 0.03f + basicArmRotationZ
        player.rightArm.rotationZ = cos(armTime + PI) * 0.03f - basicArmRotationZ

        player.leftLeg.rotationZ = sin(t * 0.4f) * 0.008f
        player.rightLeg.rotationZ = -player.leftLeg.rotationZ
        player.cape.rotationX = sin(t) * 0.01f + PI * 0.06f
        player.cape.rotationZ = sin(t * 0.6f) * 0.008f

        if (gestureWeight <= 0f) return
        applyGesture(player, gestureWeight, gesturePhase)
    }

    private fun startGesture(now: Float) {
        val candidates = Gesture.values().filter { it != Gesture.NONE && it != lastGesture }
        gesture = candidates[random.nextInt(candidates.size)]
        lastGesture = gesture
        gestureDirection = if (random.nextBoolean()) 1 else -1
        gestureStartedAt = now
        gestureDuration = when (gesture) {
            Gesture.LOOK -> 2.8f
            Gesture.STRETCH -> 3.2f
            Gesture.WAVE -> 2.4f
            Gesture.SHIFT -> 2.6f
            Gesture.NONE -> 0f
        }
        // Match ZL2's roughly eight-second idle scheduler, with a little
        // variation so the preview does not become metronomic.
        nextGestureAt = now + GESTURE_INTERVAL + random.nextFloat() * 4f
    }

    private fun applyGesture(player: PlayerModel, weight: Float, phase: Float) {
        when (gesture) {
            Gesture.LOOK -> {
                player.head.rotationY += gestureDirection * 0.55f * weight
                player.head.rotationX -= 0.12f * weight
                player.body.rotationY += gestureDirection * 0.07f * weight
            }

            Gesture.STRETCH -> {
                player.leftArm.rotationX -= 0.65f * weight
                player.rightArm.rotationX -= 0.65f * weight
                player.leftArm.rotationZ += 0.22f * weight
                player.rightArm.rotationZ -= 0.22f * weight
                player.head.rotationX -= 0.08f * weight
                player.rootY += 0.15f * weight
            }

            Gesture.WAVE -> {
                val arm = if (gestureDirection > 0) player.leftArm else player.rightArm
                val side = gestureDirection.toFloat()
                arm.rotationZ += side * (0.75f * weight + sin(phase * PI * 4f) * 0.12f * weight)
                arm.rotationX -= 0.25f * weight
                player.head.rotationZ += side * 0.08f * weight
            }

            Gesture.SHIFT -> {
                player.rootX = sin(phase * PI * 2f) * 0.18f * weight
                player.body.rotationZ = gestureDirection * 0.045f * weight
                player.head.rotationY += gestureDirection * 0.25f * weight
                player.leftLeg.rotationZ += gestureDirection * 0.025f * weight
                player.rightLeg.rotationZ += gestureDirection * 0.025f * weight
            }

            Gesture.NONE -> Unit
        }
    }

    companion object {
        private const val FIRST_GESTURE_DELAY = 6f
        private const val GESTURE_INTERVAL = 8f
    }
}
