package com.tungsten.fcllibrary.component.view;

import android.animation.AnimatorInflater;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatImageButton;

import com.tungsten.fcl.R;
import com.tungsten.fcllibrary.component.theme.ThemeEngine;
import com.tungsten.fcllibrary.util.ConvertUtils;

public class FCLMenuView extends AppCompatImageButton {

    private boolean isSelected;
    private OnSelectListener onSelectListener;

    /** 设置了 menu_title 时按“图标 + 标题 + 副标题”样式显示 */
    private String title;
    private String subtitle;
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private void readLabels(AttributeSet attrs) {
        TypedArray array = getContext().obtainStyledAttributes(attrs, R.styleable.FCLMenuView);
        title = array.getString(R.styleable.FCLMenuView_menu_title);
        subtitle = array.getString(R.styleable.FCLMenuView_menu_subtitle);
        array.recycle();
        if (title == null) return;
        int icon = dp(20);
        setPadding(dp(10), dp(9), dp(124) - dp(10) - icon, dp(9));
    }

    private int dp(float value) {
        return ConvertUtils.dip2px(getContext(), value);
    }

    private boolean compact;

    /** 非主页时菜单收成只有图标的窄栏 */
    public void setCompact(boolean value) {
        if (title == null || compact == value) return;
        compact = value;
        int width = dp(value ? 44 : 124);
        int icon = dp(20);
        int start = value ? (width - icon) / 2 : dp(10);
        setPadding(start, dp(9), width - start - icon, dp(9));
        android.view.ViewGroup.LayoutParams params = getLayoutParams();
        params.width = width;
        setLayoutParams(params);
        invalidate();
    }

    private void refreshLabelStyle() {
        setImageTintList(ColorStateList.valueOf(Color.WHITE));
        GradientDrawable content = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                isSelected
                        ? new int[]{getContext().getColor(R.color.forge_accent), getContext().getColor(R.color.forge_accent_dark)}
                        : new int[]{Color.TRANSPARENT, Color.TRANSPARENT});
        content.setCornerRadius(dp(10));
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(dp(10));
        setBackgroundDrawable(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), content, mask));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (title == null || compact) return;
        float x = dp(38);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        textPaint.setTextSize(dp(12));
        textPaint.setColor(getContext().getColor(R.color.forge_text));
        canvas.drawText(title, x, dp(subtitle == null ? 23 : 18), textPaint);
        if (subtitle == null) return;
        textPaint.setTypeface(Typeface.DEFAULT);
        textPaint.setTextSize(dp(8));
        textPaint.setColor(isSelected ? 0xDDFFFFFF : getContext().getColor(R.color.forge_text_dim));
        canvas.drawText(subtitle, x, dp(29), textPaint);
    }

    /** 主题刷新回调（registerEvent 注册，主题变化时全量执行） */
    private void refreshTheme() {
            if (title != null) {
                refreshLabelStyle();
                return;
            }
            int[][] state = {
                    {

                    }
            };
            int[] colorNormal = {
                    ThemeEngine.getInstance().getTheme().getAutoTint()
            };
            int[] colorRipple = {
                    ThemeEngine.getInstance().getTheme().getLtColor()
            };
            setImageTintList(new ColorStateList(state, isSelected ? colorSelected() : colorNormal));
            RippleDrawable drawable = new RippleDrawable(new ColorStateList(state, colorRipple), null, null);
            drawable.setRadius(ConvertUtils.dip2px(getContext(), 20));
            setBackgroundDrawable(drawable);
    }

    /** 选中态色：dkColor 不透明形态，主题色透明度不影响菜单选中的可见性 */
    private int[] colorSelected() {
        return new int[]{ThemeEngine.getInstance().getTheme().getOpaqueDkColor()};
    }

    private void init() {
        setPadding(
                ConvertUtils.dip2px(getContext(), 8f),
                ConvertUtils.dip2px(getContext(), 8f),
                ConvertUtils.dip2px(getContext(), 8f),
                ConvertUtils.dip2px(getContext(), 8f)
        );
        setScaleType(ScaleType.FIT_XY);
        setOnClickListener(view -> {
            if (!isSelected) {
                setSelected(true);
            }
        });
        setStateListAnimator(AnimatorInflater.loadStateListAnimator(getContext(), R.xml.anim_scale_large));
    }

    public void setSelected(boolean selected) {
        final boolean oldSelect = isSelected;
        isSelected = selected;
        int[][] state = {
                {

                }
        };
        int[] colorNormal = {
                ThemeEngine.getInstance().getTheme().getAutoTint()
        };
        setImageTintList(new ColorStateList(state, isSelected ? colorSelected() : colorNormal));
        if (title != null) {
            refreshLabelStyle();
        }
        if (!oldSelect && selected && onSelectListener != null) {
            onSelectListener.onSelect(this);
        }
    }

    public boolean isSelected() {
        return isSelected;
    }

    public void setOnSelectListener(OnSelectListener onSelectListener) {
        this.onSelectListener = onSelectListener;
    }

    public FCLMenuView(@NonNull Context context) {
        super(context);
        init();
        ThemeEngine.getInstance().registerEvent(this, this::refreshTheme);
    }

    public FCLMenuView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
        readLabels(attrs);
        ThemeEngine.getInstance().registerEvent(this, this::refreshTheme);
    }

    public FCLMenuView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
        readLabels(attrs);
        ThemeEngine.getInstance().registerEvent(this, this::refreshTheme);
    }

    public interface OnSelectListener {
        void onSelect(FCLMenuView view);
    }
}
