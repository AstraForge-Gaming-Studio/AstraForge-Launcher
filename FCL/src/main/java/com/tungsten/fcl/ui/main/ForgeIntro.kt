package com.tungsten.fcl.ui.main

import android.view.View
import android.view.animation.BounceInterpolator
import com.mio.skin.ForgeEmotes
import com.mio.skin.SkinRenderer
import com.tungsten.fcl.R
import com.tungsten.fcllibrary.component.theme.ThemeEngine

/** 打开 App 时的一次性开场：面板掉落，角色走进来，掏出 Change Skin 按钮并蹲下装好。 */
object ForgeIntro {
    private var played = false

    @JvmStatic
    fun play(root: View, renderer: SkinRenderer, emotes: ForgeEmotes) {
        if (played) return
        played = true
        val drop = listOf(
            R.id.skin_card, R.id.customize_title, R.id.customize_sub,
            R.id.wallpaper, R.id.animations
        ).map { root.findViewById(it) as View }
        val height = root.resources.displayMetrics.heightPixels.toFloat()
        drop.forEachIndexed { index, view ->
            view.translationY = -height
            view.animate().translationY(0f)
                .setStartDelay(200L + index * 120L)
                .setDuration(900L)
                .setInterpolator(BounceInterpolator())
                .start()
        }
        // 关闭了皮肤模型时没有角色来装按钮
        if (ThemeEngine.getInstance().getTheme().closeSkinModel) return

        val button = root.findViewById(R.id.change_skin) as View
        val viewer = root.findViewById(R.id.skin_viewer) as View
        renderer.requestIntro()
        if (renderer.sceneClock < 0f) return
        button.alpha = 0f
        button.isEnabled = false
        val started = System.currentTimeMillis()

        fun finish() {
            button.alpha = 1f
            button.isEnabled = true
            button.translationX = 0f
            button.translationY = 0f
            button.scaleX = 1f
            button.scaleY = 1f
            viewer.translationY = 0f
        }

        val step = object : Runnable {
            override fun run() {
                val clock = renderer.sceneClock
                // 剧情结束、被打断或超时：一切归位
                if (clock < 0f || System.currentTimeMillis() - started > 25_000L) {
                    finish()
                    return
                }
                if (viewer.height > 0) carry(clock, button, viewer)
                button.postOnAnimation(this)
            }
        }
        button.postOnAnimation(step)
    }

    private fun ease(clock: Float, from: Float, to: Float): Float {
        val p = ((clock - from) / (to - from)).coerceIn(0f, 1f)
        return p * p * (3f - 2f * p)
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    /** 按钮跟着角色的手走：口袋 → 举在胸前 → 蹲下放到原位。时间点与 PetIntro 对应。 */
    private fun carry(clock: Float, button: View, viewer: View) {
        val h = viewer.height.toFloat()
        // 蹲下
        viewer.translationY = 0.44f * h * (ease(clock, 11.0f, 11.7f) - ease(clock, 12.1f, 12.6f))
        if (clock < 10.0f) {
            button.alpha = 0f
            return
        }
        button.alpha = 1f
        val slotX = button.left + button.width / 2f
        val slotY = button.top + button.height / 2f
        val centerX = viewer.left + viewer.width / 2f
        val pocketX = centerX - 0.11f * h
        val pocketY = viewer.top + 0.62f * h
        val holdY = viewer.top + 0.47f * h

        val out = ease(clock, 10.0f, 10.6f)
        val down = ease(clock, 11.0f, 11.8f)
        val x = lerp(lerp(pocketX, centerX, out), slotX, down)
        val y = lerp(lerp(pocketY, holdY, out), slotY, down)
        var scale = lerp(lerp(0.15f, 0.5f, out), 1f, down)
        // 按到位时弹一下
        if (clock in 11.8f..12.1f) scale = 1f + 0.12f * kotlin.math.sin((clock - 11.8f) / 0.3f * Math.PI).toFloat()
        button.translationX = x - slotX
        button.translationY = y - slotY
        button.scaleX = scale
        button.scaleY = scale
        button.isEnabled = clock >= 12.1f
    }
}
