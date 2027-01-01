package com.mio.ui.view

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.android.material.tabs.TabLayout
import com.tungsten.fcl.R

/** 用竖排卡片代替顶部页签：读取同级 tab_layout 的页签，点击时选中对应页签。 */
class ForgeRail @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    ScrollView(context, attrs) {

    private val list = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(6), dp(6), dp(6), dp(6))
    }
    private var tabs: TabLayout? = null

    private val listener = object : TabLayout.OnTabSelectedListener {
        override fun onTabSelected(tab: TabLayout.Tab) = highlight()
        override fun onTabUnselected(tab: TabLayout.Tab) = Unit
        override fun onTabReselected(tab: TabLayout.Tab) = Unit
    }

    init {
        addView(list, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        post {
            val source = (parent as? View)?.findViewById<TabLayout>(R.id.tab_layout) ?: return@post
            tabs = source
            source.removeOnTabSelectedListener(listener)
            source.addOnTabSelectedListener(listener)
            build(source)
        }
    }

    override fun onDetachedFromWindow() {
        tabs?.removeOnTabSelectedListener(listener)
        super.onDetachedFromWindow()
    }

    private fun build(source: TabLayout) {
        list.removeAllViews()
        for (index in 0 until source.tabCount) {
            val tab = source.getTabAt(index) ?: continue
            val item = TextView(context).apply {
                text = tab.text
                textSize = 11f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER_VERTICAL
                maxLines = 2
                setPadding(dp(8), dp(9), dp(6), dp(9))
                compoundDrawablePadding = dp(6)
                val icon = tab.icon?.constantState?.newDrawable()?.mutate()
                icon?.setTint(Color.WHITE)
                icon?.setBounds(0, 0, dp(18), dp(18))
                setCompoundDrawablesRelative(icon, null, null, null)
                setOnClickListener { source.getTabAt(index)?.select() }
            }
            list.addView(item, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(4) })
            item.translationY = -dp(300).toFloat()
            item.animate().translationY(0f).setStartDelay(index * 50L).setDuration(450)
                .setInterpolator(OvershootInterpolator()).start()
        }
        highlight()
    }

    private fun highlight() {
        val selected = tabs?.selectedTabPosition ?: return
        for (index in 0 until list.childCount) {
            list.getChildAt(index).background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                if (index == selected) intArrayOf(context.getColor(R.color.forge_accent), context.getColor(R.color.forge_accent_dark))
                else intArrayOf(context.getColor(R.color.forge_card_soft), context.getColor(R.color.forge_card_soft))
            ).apply { cornerRadius = dp(12).toFloat() }
        }
    }
}
