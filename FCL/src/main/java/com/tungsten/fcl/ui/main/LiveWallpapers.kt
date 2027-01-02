package com.tungsten.fcl.ui.main

import android.content.Context
import java.io.File

/** assets/wallpapers 里内置的动态壁纸：随机顺序轮播，可关闭。 */
object LiveWallpapers {
    private const val DIR = "wallpapers"
    private const val PREFS = "forge_wallpaper"
    private var order: List<String> = emptyList()
    private var index = 0

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(context: Context) = prefs(context).getBoolean("enabled", true)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean("enabled", enabled).apply()
    }

    private fun list(context: Context): List<String> {
        if (order.isEmpty()) {
            order = context.assets.list(DIR).orEmpty().filter { it.endsWith(".mp4") }.shuffled()
        }
        return order
    }

    fun next(context: Context) {
        val size = list(context).size
        if (size > 0) index = (index + 1) % size
    }

    fun currentName(context: Context): String? = list(context).getOrNull(index)
        ?.removeSuffix(".mp4")
        ?.split('-')
        ?.joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }

    /** VideoView 不能直接读 assets，首次使用时复制到缓存目录。 */
    fun currentPath(context: Context): String? {
        if (!isEnabled(context)) return null
        val name = list(context).getOrNull(index) ?: return null
        return extract(context.applicationContext, name)
    }

    /** 提前在后台复制下一张，切换壁纸时界面不卡顿。 */
    fun prefetchNext(context: Context) {
        val all = list(context)
        if (all.isEmpty()) return
        val name = all[(index + 1) % all.size]
        val app = context.applicationContext
        Thread { extract(app, name) }.start()
    }

    @Synchronized
    private fun extract(context: Context, name: String): String? {
        val target = File(File(context.cacheDir, DIR), name)
        return try {
            val size = context.assets.openFd("$DIR/$name").use { it.length }
            if (target.length() != size) {
                target.parentFile?.mkdirs()
                context.assets.open("$DIR/$name").use { input ->
                    target.outputStream().use { input.copyTo(it) }
                }
            }
            target.absolutePath
        } catch (e: java.io.IOException) {
            null
        }
    }
}
