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
