package com.mio.skin

import com.mio.datastore.SkinAnimationSetting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class IdleAnimationTest {

    @Test
    fun freshSkinSettingsUseIdle() {
        assertEquals("idle", SkinAnimationSetting().animationId)
    }

    @Test
    fun idleDoesNotUseWalkingLegSwing() {
        val animation = IdleAnimation()
        val model = PlayerModel()
        model.leftLeg.rotationX = 1f
        model.rightLeg.rotationX = -1f
        model.rootX = 2f
        repeat(180) {
            animation.update(model, 1f / 60f)
        }

        assertEquals(0f, model.leftLeg.rotationX, 0.0001f)
        assertEquals(0f, model.rightLeg.rotationX, 0.0001f)
        assertEquals(0f, model.rootX, 0.0001f)
        assertTrue(
            abs(model.head.rotationX) + abs(model.head.rotationY) + abs(model.rootY) > 0f
        )
    }

    @Test
    fun savedWalkingChoiceAndUnknownFallbackArePreserved() {
        val walking = SkinAnimations.byId("walking")
        assertTrue(walking is WalkingAnimation)
        assertEquals("walking", SkinAnimations.idOf(walking))
        assertTrue(SkinAnimations.byId("not-an-animation") is IdleAnimation)
    }

    @Test
    fun ambientSequenceIsFiniteAndDeterministic() {
        val first = IdleAnimation()
        val second = IdleAnimation()
        val firstModel = PlayerModel()
        val secondModel = PlayerModel()

        repeat(60 * 35) {
            first.update(firstModel, 1f / 60f)
            second.update(secondModel, 1f / 60f)
            assertFinite(firstModel)
            assertEquals(firstModel.head.rotationY, secondModel.head.rotationY, 0f)
            assertEquals(firstModel.leftArm.rotationZ, secondModel.leftArm.rotationZ, 0f)
            assertEquals(firstModel.rootX, secondModel.rootX, 0f)
        }
    }

    private fun assertFinite(model: PlayerModel) {
        val values = listOf(
            model.rootX, model.rootY, model.rootZ,
            model.rootRotationX, model.rootRotationY, model.rootRotationZ,
            model.head.rotationX, model.head.rotationY, model.head.rotationZ,
            model.leftArm.rotationX, model.leftArm.rotationY, model.leftArm.rotationZ,
            model.rightArm.rotationX, model.rightArm.rotationY, model.rightArm.rotationZ,
            model.cape.rotationX, model.cape.rotationZ
        )
        values.forEach { assertTrue(it.isFinite()) }
    }
}
