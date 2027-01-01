package com.movtery.petlib

import com.movtery.petlib.engine.AnimFrame

/** A time-driven scripted scene for the player model. */
interface PetScene {
    val clock: Float
    val offsetX: Float
    val yaw: Float
    val visible: Boolean
    val finished: Boolean
    fun advance(deltaSeconds: Float)
    fun pose(idle: AnimFrame): AnimFrame
}
