package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.format.DateFormat;
import android.util.AttributeSet;
import android.view.Choreographer;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * Minimalist offline Floating Clock screensaver (inspired by cleanyourtv's floating-clock add-on):
 * - First 5 digits (HH:mm:S1) float gently in place with smooth upward carry transitions.
 * - Final seconds digit (S2) flows continuously upward as a swaying, fading stream over a subtle ambient glow.
 * - Zero-GC Choreographer rendering (no allocations per frame) and built-in burn-in drift protection.
 */
public final class FloatingClockView extends View {

    private static final String[] DIGITS = {"0", "1", "2", "3", "4", "5", "6", "7", "8", "9"};

    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint digitPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint colonPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint streamPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint datePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Calendar cal = Calendar.getInstance();
    private final SimpleDateFormat dateFmt = new SimpleDateFormat("EEEE · d 'de' MMMM", Locale.getDefault());
    private final float density;

    private String clockFormat = "system";
    private boolean running = false;
    private long startNs = -1L;

    // Last observed 5 static digits: H1, H2, M1, M2, S1
    private final int[] curDigits = {-1, -1, -1, -1, -1};
    private final int[] prevDigits = {-1, -1, -1, -1, -1};
    private final long[] carryStartMs = new long[5];
    private static final float CARRY_DURATION_MS = 520f;

    private String cachedDateStr = "";
    private int cachedDayOfYear = -1;
    private float digitAdvance;
    private float colonAdvance;
    private float digitBaselineOffset;

    private final Choreographer.FrameCallback frameCallback = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long frameTimeNanos) {
            if (!running) return;
            if (startNs < 0L) startNs = frameTimeNanos;
            invalidate();
            Choreographer.getInstance().postFrameCallback(this);
        }
    };

    public FloatingClockView(Context context) {
        this(context, null);
    }

    public FloatingClockView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public FloatingClockView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        density = context.getResources().getDisplayMetrics().density;

        Typeface lightTf = null;
        try {
            lightTf = context.getResources().getFont(R.font.inter_light);
        } catch (Exception ignored) { }

        digitPaint.setColor(0xF5FFFFFF);
        digitPaint.setTextAlign(Paint.Align.CENTER);
        digitPaint.setFontFeatureSettings("tnum");
        if (lightTf != null) digitPaint.setTypeface(lightTf);

        colonPaint.setColor(0x70FFFFFF);
        colonPaint.setTextAlign(Paint.Align.CENTER);
        if (lightTf != null) colonPaint.setTypeface(lightTf);

        streamPaint.setColor(0xFFFFFFFF);
        streamPaint.setTextAlign(Paint.Align.CENTER);
        streamPaint.setFontFeatureSettings("tnum");
        if (lightTf != null) streamPaint.setTypeface(lightTf);

        datePaint.setColor(0x7AFFFFFF);
        datePaint.setTextAlign(Paint.Align.CENTER);
        datePaint.setLetterSpacing(0.16f);
        if (lightTf != null) datePaint.setTypeface(lightTf);
    }

    public void setClockFormat(String format) {
        this.clockFormat = format != null ? format : "system";
    }

    public void start() {
        if (running) return;
        running = true;
        startNs = -1L;
        Choreographer.getInstance().postFrameCallback(frameCallback);
    }

    public void stop() {
        running = false;
        Choreographer.getInstance().removeFrameCallback(frameCallback);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) return;

        float textSize = Math.min(h * 0.24f, w * 0.125f);
        digitPaint.setTextSize(textSize);
        colonPaint.setTextSize(textSize * 0.86f);
        streamPaint.setTextSize(textSize);
        datePaint.setTextSize(Math.max(12f * density, textSize * 0.135f));

        digitAdvance = digitPaint.measureText("0") * 1.06f;
        colonAdvance = colonPaint.measureText(":") * 1.35f;
        Paint.FontMetrics fm = digitPaint.getFontMetrics();
        digitBaselineOffset = -(fm.ascent + fm.descent) / 2f;

        float glowRadius = Math.max(w, h) * 0.46f;
        glowPaint.setShader(new RadialGradient(
                0f, 0f, glowRadius,
                new int[]{0x2E38BDF8, 0x1A6366F1, 0x00000000},
                new float[]{0f, 0.48f, 1f},
                Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        canvas.drawColor(0xFF000000);

        long nowMs = System.currentTimeMillis();
        cal.setTimeInMillis(nowMs);
        double tSec = (nowMs % 3_600_000L) / 1000.0;

        // Gentle burn-in drift across the screen (slow Lissajous figure-8)
        float driftX = (float) Math.sin(tSec * 0.031) * (w * 0.045f);
        float driftY = (float) Math.cos(tSec * 0.023) * (h * 0.035f);

        // Subtle ambient glow behind the floating clock
        canvas.save();
        float glowCx = w * 0.5f + driftX * 1.6f + (float) Math.cos(tSec * 0.14) * (24f * density);
        float glowCy = h * 0.5f + driftY * 1.6f + (float) Math.sin(tSec * 0.11) * (18f * density);
        canvas.translate(glowCx, glowCy);
        canvas.drawCircle(0f, 0f, Math.max(w, h) * 0.46f, glowPaint);
        canvas.restore();

        boolean use24h = "24".equals(clockFormat)
                || (!"12".equals(clockFormat) && DateFormat.is24HourFormat(getContext()));
        int hour = use24h ? cal.get(Calendar.HOUR_OF_DAY) : cal.get(Calendar.HOUR);
        if (!use24h && hour == 0) hour = 12;
        int min = cal.get(Calendar.MINUTE);
        int sec = cal.get(Calendar.SECOND);
        float secFrac = (nowMs % 1000L) / 1000f;

        int h1 = hour / 10;
        int h2 = hour % 10;
        int m1 = min / 10;
        int m2 = min % 10;
        int s1 = sec / 10;
        int s2 = sec % 10;

        updateCarry(0, h1, nowMs);
        updateCarry(1, h2, nowMs);
        updateCarry(2, m1, nowMs);
        updateCarry(3, m2, nowMs);
        updateCarry(4, s1, nowMs);

        // Total horizontal width: 6 digits + 2 colons
        float totalW = digitAdvance * 6f + colonAdvance * 2f;
        float startX = (w - totalW) * 0.5f + driftX;
        float centerY = h * 0.48f + driftY;
        float baseLineY = centerY + digitBaselineOffset;

        // Positions of the 5 floating digits + 2 colons
        float x = startX + digitAdvance * 0.5f;
        drawFloatingDigit(canvas, 0, x, baseLineY, tSec, nowMs);
        x += digitAdvance;
        drawFloatingDigit(canvas, 1, x, baseLineY, tSec + 0.7, nowMs);
        x += digitAdvance * 0.5f + colonAdvance * 0.5f;
        float colonBob1 = (float) Math.sin(tSec * 0.85 + 0.4) * (3f * density);
        canvas.drawText(":", x, baseLineY - 4f * density + colonBob1, colonPaint);

        x += colonAdvance * 0.5f + digitAdvance * 0.5f;
        drawFloatingDigit(canvas, 2, x, baseLineY, tSec + 1.4, nowMs);
        x += digitAdvance;
        drawFloatingDigit(canvas, 3, x, baseLineY, tSec + 2.1, nowMs);
        x += digitAdvance * 0.5f + colonAdvance * 0.5f;
        float colonBob2 = (float) Math.sin(tSec * 0.85 + 1.8) * (3f * density);
        canvas.drawText(":", x, baseLineY - 4f * density + colonBob2, colonPaint);

        x += colonAdvance * 0.5f + digitAdvance * 0.5f;
        drawFloatingDigit(canvas, 4, x, baseLineY, tSec + 2.8, nowMs);

        // Final seconds digit (S2): continuous upward swaying, fading stream
        x += digitAdvance;
        drawSecondsStream(canvas, s2, secFrac, x, baseLineY, tSec);

        // Subtle date line below
        int day = cal.get(Calendar.DAY_OF_YEAR);
        if (day != cachedDayOfYear) {
            cachedDayOfYear = day;
            cachedDateStr = dateFmt.format(cal.getTime()).toUpperCase(Locale.getDefault());
        }
        float dateY = centerY + digitPaint.getTextSize() * 0.74f;
        canvas.drawText(cachedDateStr, w * 0.5f + driftX, dateY, datePaint);
    }

    private void updateCarry(int slot, int nextVal, long nowMs) {
        if (curDigits[slot] == -1) {
            curDigits[slot] = nextVal;
            prevDigits[slot] = nextVal;
            carryStartMs[slot] = 0L;
        } else if (curDigits[slot] != nextVal) {
            prevDigits[slot] = curDigits[slot];
            curDigits[slot] = nextVal;
            carryStartMs[slot] = nowMs;
        }
    }

    private void drawFloatingDigit(Canvas canvas, int slot, float cx, float baseLineY, double phase, long nowMs) {
        float floatY = (float) Math.sin(phase * 0.75) * (4.5f * density);
        float floatX = (float) Math.cos(phase * 0.55) * (1.8f * density);
        int cur = curDigits[slot];
        int prev = prevDigits[slot];
        long elapsed = nowMs - carryStartMs[slot];

        if (carryStartMs[slot] > 0L && elapsed >= 0L && elapsed < CARRY_DURATION_MS && prev >= 0 && prev != cur) {
            float t = elapsed / CARRY_DURATION_MS;
            float inv = 1f - t;
            float eased = 1f - inv * inv * inv; // cubic ease-out
            float travel = digitPaint.getTextSize() * 0.42f;

            // Outgoing digit drifts upward and fades out
            digitPaint.setAlpha(Math.round(245 * (1f - eased)));
            canvas.drawText(DIGITS[prev], cx + floatX, baseLineY + floatY - travel * eased, digitPaint);

            // Incoming digit rises smoothly into place
            digitPaint.setAlpha(Math.round(245 * eased));
            canvas.drawText(DIGITS[cur], cx + floatX, baseLineY + floatY + travel * (1f - eased), digitPaint);
            digitPaint.setAlpha(245);
        } else {
            digitPaint.setAlpha(245);
            canvas.drawText(DIGITS[cur], cx + floatX, baseLineY + floatY, digitPaint);
        }
    }

    private void drawSecondsStream(Canvas canvas, int currentSecondUnit, float secFrac, float cx, float baseLineY, double tSec) {
        float spacing = digitPaint.getTextSize() * 0.92f;
        // Draw previous, current, and next unit digits flowing smoothly upward with a gentle horizontal sway
        for (int offset = -1; offset <= 1; offset++) {
            int digit = (currentSecondUnit + offset + 10) % 10;
            // Normalized vertical position relative to center (0 = center, negative = above, positive = below)
            float rel = offset - secFrac;
            float y = baseLineY + rel * spacing;
            float sway = (float) Math.sin((tSec + offset * 0.65) * 1.4) * (5f * density);
            // Smooth bell-curve fade: crisp at center (rel=0), softly fading away above and below
            float dist = Math.abs(rel);
            float alpha = Math.max(0f, 1f - dist * 0.88f);
            alpha = alpha * alpha;
            if (alpha <= 0.02f) continue;
            streamPaint.setAlpha(Math.round(240 * alpha));
            canvas.drawText(DIGITS[digit], cx + sway, y, streamPaint);
        }
    }
}
