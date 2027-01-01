package com.tungsten.fcl.ui.main

import android.view.View
import android.view.animation.BounceInterpolator
import android.view.animation.OvershootInterpolator
import com.mio.skin.ForgeEmotes
import com.mio.skin.SkinRenderer
import com.tungsten.fcl.R
import com.tungsten.fcllibrary.component.theme.ThemeEngine

/** 打开 App 时的一次性开场：面板掉落，角色走进来并亲手装上 Change Skin 按钮。 */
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
        button.alpha = 0f
        var placed = false
        fun place() {
            if (placed) return
            placed = true
            val density = root.resources.displayMetrics.density
            button.bringToFront()
            button.alpha = 1f
            // 从角色口袋位置飞到按钮原位
            button.translationX = 24f * density
            button.translationY = viewer.top + viewer.height * 0.62f - (button.top + button.height / 2f)
            button.scaleX = 0.1f
            button.scaleY = 0.1f
            button.rotation = -200f
            button.animate().translationX(0f).translationY(0f).scaleX(1f).scaleY(1f).rotation(0f)
                .setDuration(700L)
                .setInterpolator(OvershootInterpolator())
                .start()
        }
        emotes.onPlaceButton = Runnable { place() }
        // 剧情被打断时也要保证按钮出现
        button.postDelayed({ place() }, 20_000L)
        renderer.requestIntro()
    }
}
