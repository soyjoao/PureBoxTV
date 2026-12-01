package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/** Minimalist tvOS/iOS-style toggle switch (40x22dp track, 16dp thumb) with D-pad focus ring. */
public final class TvSwitchView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint focusPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF trackRect = new RectF();
    private final float density;
    private boolean checked;

    public TvSwitchView(Context context) {
        this(context, null);
    }

    public TvSwitchView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public TvSwitchView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        density = context.getResources().getDisplayMetrics().density;
        focusPaint.setStyle(Paint.Style.STROKE);
        focusPaint.setStrokeWidth(2f * density);
        focusPaint.setColor(0xFF38BDF8);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setClickable(true);
    }

    public void setChecked(boolean value) {
        if (checked != value) {
            checked = value;
            setSelected(value);
            invalidate();
        }
    }

    public boolean isChecked() {
        return checked;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        // Extra 2dp inset on each side for the focus ring so it never clips
        int w = Math.round(44f * density);
        int h = Math.round(26f * density);
        setMeasuredDimension(resolveSize(w, widthMeasureSpec), resolveSize(h, heightMeasureSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float inset = 2f * density;
        float w = getWidth();
        float h = getHeight();
        trackRect.set(inset, inset, w - inset, h - inset);
        float radius = trackRect.height() / 2f;

        trackPaint.setColor(checked ? 0xFFFFFFFF : 0x33FFFFFF);
        canvas.drawRoundRect(trackRect, radius, radius, trackPaint);

        if (isFocused()) {
            canvas.drawRoundRect(trackRect, radius, radius, focusPaint);
        }

        float thumbDiameter = 16f * density;
        float thumbRadius = thumbDiameter / 2f;
        float pad = 3f * density;
        float cx = checked ? (trackRect.right - pad - thumbRadius) : (trackRect.left + pad + thumbRadius);
        float cy = trackRect.centerY();
        thumbPaint.setColor(checked ? 0xFF0F172A : 0xD9FFFFFF);
        canvas.drawCircle(cx, cy, thumbRadius, thumbPaint);
    }
}
