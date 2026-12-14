package net.kdt.pojavlaunch.astraforge.client

import java.io.File

/** Local IPC for optional client-only sky/weather presentation. */
object ClientVisualBridge {
    fun sync(gameDir: File) {
        val file = File(gameDir, "config/astraforge_visual.properties")
        file.parentFile?.mkdirs()
        val temp = File(file.parentFile, "astraforge_visual.properties.tmp")
        val nextStamp = maxOf(System.currentTimeMillis(), file.lastModified() + 1L)
        try {
            temp.writeText("time=${AstraForgeClientStore.visualTimeMode}\nweather=${AstraForgeClientStore.visualWeatherMode}\n")
            check(temp.renameTo(file)) { "Could not save visual settings" }
            file.setLastModified(nextStamp)
        } finally { temp.delete() }
    }
}
