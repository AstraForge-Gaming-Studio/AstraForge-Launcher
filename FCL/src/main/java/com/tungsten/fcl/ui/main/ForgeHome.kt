package com.tungsten.fcl.ui.main

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.view.View
import android.widget.TextView
import com.tungsten.fcl.R
import java.util.Calendar

/** 主页的小动效：按时间问候、轮换提示、模型脚下的呼吸光圈。 */
object ForgeHome {
    private const val TIP_INTERVAL = 8000L

    @JvmStatic
    fun attach(root: View) {
        val title = root.findViewById<TextView>(R.id.customize_title)
        val tip = root.findViewById<TextView>(R.id.customize_sub)
        val glow = root.findViewById<View>(R.id.stage_glow)
        val tips = root.resources.getStringArray(R.array.forge_tips)
        var index = 0

        val pulse = ObjectAnimator.ofFloat(glow, View.ALPHA, 0.45f, 1f).apply {
            duration = 1800
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
        }
        val rotate = object : Runnable {
            override fun run() {
                tip.animate().alpha(0f).setDuration(200).withEndAction {
                    tip.text = tips[index++ % tips.size]
                    tip.animate().alpha(1f).setDuration(200).start()
                }.start()
                tip.postDelayed(this, TIP_INTERVAL)
            }
        }

        fun start() {
            title.setText(
                when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
                    in 5..11 -> R.string.forge_morning
                    in 12..16 -> R.string.forge_afternoon
                    in 17..20 -> R.string.forge_evening
                    else -> R.string.forge_night
                }
            )
            tip.removeCallbacks(rotate)
            tip.post(rotate)
            pulse.start()
        }

        root.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = start()
            override fun onViewDetachedFromWindow(v: View) {
                tip.removeCallbacks(rotate)
                pulse.cancel()
            }
        })
        if (root.isAttachedToWindow) start()
    }
}
