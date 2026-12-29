// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

/**
 * Lightweight, theme aware Material 3 Canvas bar chart displaying five axis
 * daily value ratios (Protein, Carbs, Fats, Fiber, Sodium) from
 * {@link MacroNutritionalChartHelper#calculateRadarChartAngles}.
 */
public class MacroRadarChartView extends View {

    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF trackRect = new RectF();
    private final RectF fillRect = new RectF();

    private final float[] ratios = new float[5];
    private final int[] barColors = new int[5];
    private String[] axisLabels;

    public MacroRadarChartView(Context context) {
        super(context);
        init(context);
    }

    public MacroRadarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public MacroRadarChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        float textPx = Math.min(spToPx(11f), dpToPx(16f));
        labelPaint.setTextSize(textPx);
        labelPaint.setColor(resolveAttrColor(context, R.attr.kitchenTextMain, 0xFF1C1B1F));

        valuePaint.setTextSize(textPx);
        valuePaint.setTextAlign(Paint.Align.RIGHT);
        valuePaint.setColor(resolveAttrColor(context, R.attr.kitchenTextSecondary, 0xFF5A5A5A));

        trackPaint.setColor(resolveAttrColor(context, R.attr.kitchenOutline, 0x22000000));
        trackPaint.setAlpha(70);

        int primary = resolveAttrColor(context, R.attr.kitchenPrimary,
                ContextCompat.getColor(context, R.color.success));
        int success = ContextCompat.getColor(context, R.color.success);
        barColors[0] = primary;
        barColors[1] = 0xFFD97706; // Amber for carbs
        barColors[2] = 0xFFB45309; // Warm bronze for fats
        barColors[3] = success;    // Green for fiber
        barColors[4] = 0xFF64748B; // Slate for sodium

        axisLabels = new String[]{
                context.getString(R.string.macro_axis_protein),
                context.getString(R.string.macro_axis_carbs),
                context.getString(R.string.macro_axis_fats),
                context.getString(R.string.macro_axis_fiber),
                context.getString(R.string.macro_axis_sodium)
        };
    }

    public void setRatios(float[] radarRatios) {
        if (radarRatios == null || radarRatios.length < 5) {
            for (int i = 0; i < 5; i++) ratios[i] = 0f;
            setVisibility(GONE);
            return;
        }
        boolean anyPositive = false;
        StringBuilder desc = new StringBuilder();
        for (int i = 0; i < 5; i++) {
            float clamped = Math.max(0f, Math.min(1f, radarRatios[i]));
            ratios[i] = clamped;
            if (clamped > 0f) anyPositive = true;
            if (i > 0) desc.append(", ");
            desc.append(axisLabels[i]).append(' ').append(Math.round(clamped * 100f)).append('%');
        }
        setContentDescription(desc.toString());
        setVisibility(anyPositive ? VISIBLE : GONE);
        invalidate();
    }

    public float[] getRatios() {
        return ratios.clone();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredHeight = (int) dpToPx(112f) + getPaddingTop() + getPaddingBottom();
        int width = resolveSize((int) dpToPx(240f), widthMeasureSpec);
        int height = resolveSize(desiredHeight, heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth() - getPaddingLeft() - getPaddingRight();
        if (w <= 0f) return;
        float startX = getPaddingLeft();
        float labelWidth = Math.min(dpToPx(64f), w * 0.28f);
        float valueWidth = Math.min(dpToPx(42f), w * 0.18f);
        float barStartX = startX + labelWidth + dpToPx(8f);
        float barEndX = getWidth() - getPaddingRight() - valueWidth - dpToPx(8f);
        float barMaxW = Math.max(dpToPx(24f), barEndX - barStartX);
        float barHeight = dpToPx(8f);
        float radius = barHeight / 2f;
        float rowHeight = (getHeight() - getPaddingTop() - getPaddingBottom()) / 5f;
        Paint.FontMetrics fm = labelPaint.getFontMetrics();

        for (int i = 0; i < 5; i++) {
            float centerY = getPaddingTop() + rowHeight * (i + 0.5f);
            float baseline = centerY - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(axisLabels[i], startX, baseline, labelPaint);

            float top = centerY - barHeight / 2f;
            trackRect.set(barStartX, top, barStartX + barMaxW, top + barHeight);
            canvas.drawRoundRect(trackRect, radius, radius, trackPaint);

            if (ratios[i] > 0f) {
                fillPaint.setColor(barColors[i]);
                float fillW = Math.max(barHeight, barMaxW * ratios[i]);
                fillRect.set(barStartX, top, Math.min(barStartX + barMaxW, barStartX + fillW), top + barHeight);
                canvas.drawRoundRect(fillRect, radius, radius, fillPaint);
            }
            String pct = Math.round(ratios[i] * 100f) + "%";
            canvas.drawText(pct, getWidth() - getPaddingRight(), baseline, valuePaint);
        }
    }

    private float dpToPx(float dp) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }

    private float spToPx(float sp) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, getResources().getDisplayMetrics());
    }

    private static int resolveAttrColor(Context context, int attrRes, int fallback) {
        TypedValue tv = new TypedValue();
        if (context.getTheme().resolveAttribute(attrRes, tv, true)) {
            if (tv.resourceId != 0) {
                return ContextCompat.getColor(context, tv.resourceId);
            }
            return tv.data;
        }
        return fallback;
    }
}
