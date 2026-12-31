package com.mio.skin

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.mio.datastore.appSettingsDataStore
import com.tungsten.fcl.FCLApp
import com.tungsten.fcl.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Skin preview sound effects. The existing tap-sound preference controls both the original
 * tap and the PetLib anger/exit/yawn effects; each resource has its own load-complete bit.
 */
object SkinTapSound {
    private const val TAP = 0
    private const val ANGRY = 1
    private const val LEAVE = 2
    private const val YAWN = 3

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private val soundIds = IntArray(4)

    private var soundPool: SoundPool? = null

    @Volatile
    private var loadedMask = 0

    /** Whether skin preview sounds are enabled (synchronized with DataStore). */
    @Volatile
    var isEnabled = true
        private set

    /** Idempotent preload of all short preview sounds and asynchronous preference restore. */
    fun preload(context: Context) {
        if (soundPool != null) return
        synchronized(lock) {
            if (soundPool != null) return
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attributes).build()
            pool.setOnLoadCompleteListener { _, soundId, status ->
                synchronized(lock) {
                    val index = soundIds.indexOf(soundId)
                    if (status == 0 && index >= 0) {
                        loadedMask = loadedMask or (1 shl index)
                    }
                }
            }
            val resources = intArrayOf(
                R.raw.skin_tap,
                R.raw.pet_angry,
                R.raw.pet_leave,
                R.raw.pet_yawn,
            )
            for ((index, resource) in resources.withIndex()) {
                soundIds[index] = pool.load(context.applicationContext, resource, 1)
            }
            soundPool = pool
            scope.launch {
                isEnabled = FCLApp.getAppContext()
                    .appSettingsDataStore.data.first().skinAnimation.tapSoundEnabled
            }
        }
    }

    /** Original single-tap sound. */
    fun play() = play(TAP)

    fun playAngry() = play(ANGRY)

    fun playLeave() = play(LEAVE)

    fun playYawn() = play(YAWN)

    private fun play(index: Int) {
        if (!isEnabled || !isLoaded(index)) return
        soundPool?.play(soundIds[index], 0.8f, 0.8f, 1, 0, 1f)
    }

    private fun isLoaded(index: Int): Boolean = synchronized(lock) {
        loadedMask and (1 shl index) != 0
    }

    /** Updates both the in-memory switch and the persisted setting. */
    fun setEnabled(value: Boolean) {
        isEnabled = value
        scope.launch {
            FCLApp.getAppContext().appSettingsDataStore.updateData {
                it.copy(skinAnimation = it.skinAnimation.copy(tapSoundEnabled = value))
            }
        }
    }
}
