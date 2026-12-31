package com.mio.skin

import com.movtery.petlib.engine.AnimFrame
import com.movtery.petlib.engine.Quat
import com.movtery.petlib.engine.Vec3

/**
 * Converts the existing skinview3d PlayerModel pose to PetLib's GLTF-basis animation frame.
 * The legacy-preview model in PetLib has independent joints with the same pivots, so this
 * adapter preserves all existing animation classes instead of replacing their formulas.
 */
internal class PetLibPoseBridge(private val player: PlayerModel) {
    fun frame(): AnimFrame {
        val rootScale = Vec3(player.rootScaleXZ, player.rootScaleY, player.rootScaleXZ)
        // Root scaling is anchored at the feet in FCL. PetLib scales around its
        // root node, so rotate the pivot compensation with the root animation.
        val scaleCompensation = Quat.fromEulerXYZ(
            player.rootRotationX,
            player.rootRotationY,
            player.rootRotationZ,
        ).mulVec3(Vec3(0f, 16f * (player.rootScaleY - 1f), 0f))
        val rootOffset = Vec3(
            -player.rootX - scaleCompensation.x,
            player.rootY + scaleCompensation.y,
            -player.rootZ - scaleCompensation.z,
        )
        return AnimFrame(
            bodyRot = rotation(player.body),
            headRot = rotation(player.head),
            arms = arrayOf(rotation(player.leftArm), rotation(player.rightArm)),
            legs = arrayOf(rotation(player.leftLeg), rotation(player.rightLeg)),
            bodyPos = offset(player.body),
            headPos = player.head.posY - player.head.baseY,
            capeX = player.cape.rotationX,
            capeZ = player.cape.rotationZ,
            armOffsets = arrayOf(offset(player.leftArm), offset(player.rightArm)),
            legOffsets = arrayOf(offset(player.leftLeg), offset(player.rightLeg)),
            capeOffset = offset(player.cape),
            rootOffset = rootOffset,
            rootRot = Vec3(
                -player.rootRotationX,
                player.rootRotationY,
                -player.rootRotationZ,
            ),
            rootScale = rootScale,
        )
    }

    /** Writes [frame] back onto the player parts (inverse of [frame]) for the GPU renderer. */
    fun apply(frame: AnimFrame) {
        set(player.body, frame.bodyRot, frame.bodyPos)
        set(player.head, frame.headRot, Vec3(0f, frame.headPos, 0f))
        set(player.leftArm, frame.arms[0], frame.armOffsets[0])
        set(player.rightArm, frame.arms[1], frame.armOffsets[1])
        set(player.leftLeg, frame.legs[0], frame.legOffsets[0])
        set(player.rightLeg, frame.legs[1], frame.legOffsets[1])
        player.cape.rotationX = frame.capeX
        frame.capeZ?.let { player.cape.rotationZ = it }
        player.rootRotationX = -frame.rootRot.x
        player.rootRotationY = frame.rootRot.y
        // Roll is applied by the renderer, around the feet.
        player.rootRotationZ = 0f
        player.rootX = -frame.rootOffset.x
        player.rootY = frame.rootOffset.y
        player.rootZ = -frame.rootOffset.z
    }

    private fun set(part: PlayerModel.Part, rotation: Vec3, offset: Vec3?) {
        part.rotationX = -rotation.x
        part.rotationY = rotation.y
        part.rotationZ = -rotation.z
        part.posX = part.baseX - (offset?.x ?: 0f)
        part.posY = part.baseY + (offset?.y ?: 0f)
        part.posZ = part.baseZ - (offset?.z ?: 0f)
    }

    private fun rotation(part: PlayerModel.Part): Vec3 = Vec3(
        -part.rotationX,
        part.rotationY,
        -part.rotationZ,
    )

    private fun offset(part: PlayerModel.Part): Vec3 = Vec3(
        -(part.posX - part.baseX),
        part.posY - part.baseY,
        -(part.posZ - part.baseZ),
    )
}
