package com.mio.skin

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** 模型上方的漫画特效层：对话气泡、怒气符号、打哈欠的 z。只负责绘制，不拦截触摸。 */
class ForgeEmotes @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    View(context, attrs) {

    private var renderer: SkinRenderer? = null
    private val dp = resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    private class Symbol(val char: String, val angle: Float, val born: Long, val color: Int, val size: Float)

    private val symbols = ArrayList<Symbol>()
    private var bubble: String? = null
    private var bubbleBorn = 0L
    private var bubbleUntil = 0L
    private var seenTap = 0
    private var lastClock = -1f
    private var nextSymbolAt = 0L
    private var nextIdleAt = SystemClock.uptimeMillis() + 5000L
    private var headX = 0f

    fun bind(renderer: SkinRenderer) {
        this.renderer = renderer
        seenTap = renderer.tapSerial
        invalidate()
    }

    private fun say(line: String, millis: Long = 1800L) {
        bubble = line
        bubbleBorn = SystemClock.uptimeMillis()
        bubbleUntil = bubbleBorn + millis
    }

    private fun burst(count: Int, now: Long) {
        repeat(count) {
            symbols += Symbol(
                CURSES.random(),
                // 只向上半圈飞，避免挡住身体
                (-PI + Random.nextDouble() * PI).toFloat(),
                now + it * 40L,
                COLORS.random(),
                18f + Random.nextFloat() * 14f
            )
        }
    }

    /** 场景时间越过 [at] 的那一帧返回 true。 */
    private fun crossed(clock: Float, at: Float) = lastClock < at && clock >= at

    private fun update(r: SkinRenderer, now: Long) {
        val clock = r.sceneClock
        if (r.tapSerial != seenTap) {
            seenTap = r.tapSerial
            nextIdleAt = now + 12000L
            if (clock < 0f) {
                when (r.tapLevel) {
                    1 -> {
                        say("Hmm? What's up? 🤨")
                        burst(1, now)
                    }
                    2 -> {
                        say("Hey! Stop poking me 😠")
                        burst(4, now)
                    }
                }
            }
        }
        if (clock >= 0f) {
            if (r.sceneIsIntro) intro(clock) else angry(r, clock, now)
            nextIdleAt = now + 8000L
        } else if (now >= nextIdleAt) {
            say(IDLE_LINES.random(), 2600L)
            nextIdleAt = now + 9000L + Random.nextLong(6000L)
        }
        lastClock = clock
    }

    private fun intro(clock: Float) {
        if (crossed(clock, 1.5f)) say("Coming, coming! 🏃", 1700L)
        if (crossed(clock, 3.8f)) say("Hello there! 👋", 1600L)
        if (crossed(clock, 5.6f)) say("Everything looks good, right? 😌", 1800L)
        if (crossed(clock, 7.6f)) say("Wait... where's Change Skin? 🤨", 1600L)
        if (crossed(clock, 9.3f)) say("Oh! It's in my pocket 😏", 1400L)
        if (crossed(clock, 10.9f)) {
            say("There you go! 🔧", 1300L)
            onPlaceButton?.run()
        }
        if (crossed(clock, 12.3f)) say("Oops... my bad 😅", 2000L)
        if (crossed(clock, 14.4f)) say("All set! Let's play 😄", 2000L)
    }

    private fun angry(r: SkinRenderer, clock: Float, now: Long) {
        if (crossed(clock, 0f)) {
            say("THAT'S IT!! 🤬", 1400L)
            burst(12, now)
        }
        if (crossed(clock, 1.5f)) say("I'm leaving! 😤", 1500L)
        if (crossed(clock, 5.6f)) say("... 👀", 900L)
        if (crossed(clock, 6.6f)) say("Is he gone? 🤔", 1000L)
        if (crossed(clock, 8.4f)) say("Fine... I'm back 😒", 1300L)
        if (crossed(clock, 10f)) say("*yaaawn* 🥱", 1600L)
        if (crossed(clock, 13.1f)) say("Don't do that again 😑", 1300L)
        if (clock < 2.4f && now >= nextSymbolAt && r.sceneVisible) {
            nextSymbolAt = now + 130L
            burst(1, now)
        }
    }

    /** 点击界面按钮等事件时让角色回应。 */
    fun react(line: String) {
        if ((renderer?.sceneClock ?: 0f) < 0f) {
            say(line)
            invalidate()
        }
    }

    /** 开场剧情里角色把按钮放好的时刻。 */
    var onPlaceButton: Runnable? = null

    override fun onDraw(canvas: Canvas) {
        val r = renderer ?: return
        val now = SystemClock.uptimeMillis()
        update(r, now)
        symbols.removeAll { now - it.born > LIFE }

        val clock = r.sceneClock
        val visible = clock < 0f || r.sceneVisible
        headX = width / 2f * (1f + if (clock < 0f) 0f else r.sceneOffsetX)
        val headY = height * 0.2f

        if (visible) {
            for (s in symbols) {
                val p = (now - s.born) / LIFE.toFloat()
                if (p < 0f) continue
                val distance = (34f + 58f * (1f - (1f - p) * (1f - p))) * dp
                val x = headX + cos(s.angle) * distance
                val y = headY + sin(s.angle) * distance * 0.8f + 10f * dp
                drawOutlined(canvas, s.char, x, y, s.size * dp * min(1f, p * 6f), s.color, 1f - p * p)
            }
            if (!r.sceneIsIntro && clock in 0f..3f) {
                val pulse = 1f + 0.25f * sin(now / 70f)
                drawOutlined(canvas, "💢", headX + 30f * dp, headY - 14f * dp, 24f * dp * pulse, Color.RED, 1f)
            }
            if (!r.sceneIsIntro && clock in 10f..11.7f) {
                for (i in 0..2) {
                    val p = ((now / 1100f) + i / 3f) % 1f
                    drawOutlined(
                        canvas, "z", headX + (22f + 34f * p) * dp, headY - 40f * p * dp,
                        (10f + 14f * p) * dp, Color.WHITE, 1f - p
                    )
                }
            }
        }
        drawBubble(canvas, now, if (visible) headX else width * 0.85f)

        val busy = clock >= 0f || symbols.isNotEmpty() || bubble != null
        if (busy) postInvalidateOnAnimation() else postInvalidateDelayed(100L)
    }

    private fun drawOutlined(canvas: Canvas, value: String, x: Float, y: Float, size: Float, color: Int, alpha: Float) {
        val a = (alpha.coerceIn(0f, 1f) * 255).toInt()
        text.textSize = size
        text.style = Paint.Style.STROKE
        text.strokeWidth = 4f * dp
        text.color = Color.BLACK
        text.alpha = a
        canvas.drawText(value, x, y, text)
        text.style = Paint.Style.FILL
        text.color = color
        text.alpha = a
        canvas.drawText(value, x, y, text)
    }

    private fun drawBubble(canvas: Canvas, now: Long, anchor: Float) {
        val line = bubble ?: return
        if (now >= bubbleUntil) {
            bubble = null
            return
        }
        text.style = Paint.Style.FILL
        text.textSize = 13f * dp
        val w = text.measureText(line) + 22f * dp
        val h = 30f * dp
        val x = anchor.coerceIn(w / 2f, maxOf(w / 2f, width - w / 2f))
        val top = 4f * dp
        // 弹出时带一点回弹
        val p = min(1f, (now - bubbleBorn) / 180f)
        val scale = p + 0.25f * sin(p * PI.toFloat())
        canvas.save()
        canvas.scale(scale, scale, x, top + h)
        fill.color = Color.WHITE
        canvas.drawRoundRect(RectF(x - w / 2f, top, x + w / 2f, top + h), 14f * dp, 14f * dp, fill)
        canvas.drawCircle(x - 4f * dp, top + h + 4f * dp, 4f * dp, fill)
        canvas.drawCircle(x - 9f * dp, top + h + 11f * dp, 2.5f * dp, fill)
        text.color = Color.BLACK
        canvas.drawText(line, x, top + 20f * dp, text)
        canvas.restore()
    }

    private companion object {
        const val LIFE = 900L
        val CURSES = listOf("?", "!", "#", "@", "&", "$", "%", "3", ")", "*", "?!")
        val COLORS = intArrayOf(0xFFFF4D4D.toInt(), 0xFFFFD23F.toInt(), 0xFFFFFFFF.toInt(), 0xFFFF8A3D.toInt()).toList()
        val IDLE_LINES = listOf(
            "Wanna play? ⛏️", "I'm getting bored... 😴", "Hit LAUNCH already! 🚀",
            "What are we building today? 🏠", "Don't you dare tap me 👀", "Hi! 👋",
            "This wallpaper is nice 😍", "Did you hear a creeper? 😨"
        )
    }
}
