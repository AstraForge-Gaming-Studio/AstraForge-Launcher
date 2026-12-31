package com.movtery.petlib

import android.content.Context
import com.movtery.petlib.engine.ModelCache
import com.movtery.petlib.engine.PetEngine

/** Android host services for the platform-independent PetLib engine. */
object PetLibRuntime {
    private const val MODEL_DIRECTORY = "com/movtery/petlib/model"

    /**
     * Installs the BitmapFactory decoder and packages the built-in GLB models from assets.
     * Safe to call repeatedly; model parsing itself remains cached by ModelCache.
     */
    @JvmStatic
    fun install(context: Context) {
        val appContext = context.applicationContext
        PetEngine.decoder = AndroidImageDecoder
        ModelCache.builtinModelProvider = { name ->
            try {
                appContext.assets.open("$MODEL_DIRECTORY/$name").use { it.readBytes() }
            } catch (_: java.io.IOException) {
                null
            }
        }
    }
}
