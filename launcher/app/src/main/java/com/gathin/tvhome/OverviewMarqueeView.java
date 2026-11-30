package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Choreographer;
import android.view.View;

/**
 * Spotlight synopsis view:
 * - Unfocused: renders up to 2 crisp static lines with end ellipsis and full descender clearance.
 * - Focused (when text overflows the visible box): runs a smooth, continuous upward infinite
 *   vertical marquee with a clear vertical gap before looping back to the start, plus precise
 *   top/bottom alpha fading masks via DST_IN.
 */
public final class OverviewMarqueeView extends View {

    private static final float SPEED_DP_PER_SEC = 12.5f;
    private static final float START_PAUSE_MS = 2500f;
    private static final float LOOP_GAP_DP = 24f;
    private static final float FADE_LENGTH_DP = 7f;
    private static final float LINE_SPACING_EXTRA_DP = 2f;

    private final TextPaint paint = new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
    private final Paint maskPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private LinearGradient maskBottomOnly;
    private LinearGradient maskTopAndBottom;
    private final float density;
    private final float speedPxPerSec;
    private final float loopGapPx;
    private final float fadeLengthPx;
    private final float lineSpacingExtraPx;

    private String text = "";
    private StaticLayout staticLayout;
    private StaticLayout fullLayout;
    private int lastLayoutWidth = -1;

    private boolean scrollingRequested = false;
    private boolean canScroll = false;
    private float scrollY = 0f;
    private long animStartNs = -1L;
    private long lastFrameNs = -1L;

    private final Choreographer.FrameCallback frameCallback = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long frameTimeNanos) {
            if (!scrollingRequested || !canScroll || fullLayout == null) return;
            if (animStartNs < 0L) {
                animStartNs = frameTimeNanos;
                lastFrameNs = frameTimeNanos;
                Choreographer.getInstance().postFrameCallback(this);
                return;
            }
            float elapsedSinceStartMs = (frameTimeNanos - animStartNs) / 1_000_000f;
            float dtSec = Math.min(0.05f, Math.max(0f, (frameTimeNanos - lastFrameNs) / 1_000_000_000f));
            lastFrameNs = frameTimeNanos;

            if (elapsedSinceStartMs >= START_PAUSE_MS) {
                float cyclePx = fullLayout.getHeight() + loopGapPx;
                if (cyclePx > 0f) {
                    scrollY += speedPxPerSec * dtSec;
                    if (scrollY >= cyclePx) {
                        scrollY -= cyclePx;
                    }
                    invalidate();
                }
            }
            Choreographer.getInstance().postFrameCallback(this);
        }
    };

    public OverviewMarqueeView(Context context) {
        this(context, null);
    }

    public OverviewMarqueeView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public OverviewMarqueeView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        density = context.getResources().getDisplayMetrics().density;
        speedPxPerSec = SPEED_DP_PER_SEC * density;
        loopGapPx = LOOP_GAP_DP * density;
        fadeLengthPx = FADE_LENGTH_DP * density;
        lineSpacingExtraPx = LINE_SPACING_EXTRA_DP * density;

        paint.setColor(0xCCFFFFFF);
        paint.setTextSize(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, 11.5f, context.getResources().getDisplayMetrics()));
        try {
            Typeface tf = context.getResources().getFont(R.font.inter_regular);
            if (tf != null) paint.setTypeface(tf);
        } catch (Exception ignored) {
        }

        maskPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
    }

    public void setText(CharSequence value) {
        String next = value == null ? "" : value.toString();
        if (next.equals(text) && staticLayout != null) return;
        text = next;
        lastLayoutWidth = -1;
        resetScroll();
        rebuildLayoutsIfMeasured();
        updateMarqueeState();
        invalidate();
    }

    public void setScrolling(boolean scrolling) {
        if (scrollingRequested == scrolling) return;
        scrollingRequested = scrolling;
        resetScroll();
        updateMarqueeState();
        invalidate();
    }

    private void resetScroll() {
        Choreographer.getInstance().removeFrameCallback(frameCallback);
        scrollY = 0f;
        animStartNs = -1L;
        lastFrameNs = -1L;
    }

    private void updateMarqueeState() {
        Choreographer.getInstance().removeFrameCallback(frameCallback);
        if (scrollingRequested && canScroll && isAttachedToWindow() && getVisibility() == VISIBLE) {
            animStartNs = -1L;
            lastFrameNs = -1L;
            Choreographer.getInstance().postFrameCallback(frameCallback);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (h > 0) {
            float stop = Math.min(0.22f, fadeLengthPx / (float) h);
            maskBottomOnly = new LinearGradient(0f, 0f, 0f, h,
                    new int[]{0xFFFFFFFF, 0xFFFFFFFF, 0x00FFFFFF},
                    new float[]{0f, 1f - stop, 1f},
                    Shader.TileMode.CLAMP);
            maskTopAndBottom = new LinearGradient(0f, 0f, 0f, h,
                    new int[]{0x00FFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0x00FFFFFF},
                    new float[]{0f, stop, 1f - stop, 1f},
                    Shader.TileMode.CLAMP);
        }
        rebuildLayoutsIfMeasured();
        updateMarqueeState();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        rebuildLayoutsIfMeasured();
        updateMarqueeState();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        Choreographer.getInstance().removeFrameCallback(frameCallback);
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == VISIBLE) {
            updateMarqueeState();
        } else {
            Choreographer.getInstance().removeFrameCallback(frameCallback);
        }
    }

    private void rebuildLayoutsIfMeasured() {
        int contentW = getWidth() - getPaddingLeft() - getPaddingRight();
        int contentH = getHeight() - getPaddingTop() - getPaddingBottom();
        if (contentW <= 0 || contentH <= 0) return;
        if (contentW == lastLayoutWidth && staticLayout != null && fullLayout != null) {
            canScroll = fullLayout.getHeight() > contentH + 2;
            return;
        }
        lastLayoutWidth = contentW;
        if (text.isEmpty()) {
            staticLayout = null;
            fullLayout = null;
            canScroll = false;
            return;
        }
        staticLayout = buildLayout(text, contentW, 2, TextUtils.TruncateAt.END);
        fullLayout = buildLayout(text, contentW, Integer.MAX_VALUE, null);
        canScroll = fullLayout.getHeight() > contentH + 2;
    }

    private StaticLayout buildLayout(String src, int width, int maxLines, TextUtils.TruncateAt ellipsize) {
        StaticLayout.Builder b = StaticLayout.Builder.obtain(src, 0, src.length(), paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(lineSpacingExtraPx, 1f)
                .setIncludePad(false)
                .setMaxLines(maxLines);
        if (ellipsize != null) {
            b.setEllipsize(ellipsize).setEllipsizedWidth(width);
        }
        return b.build();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (text.isEmpty()) return;
        if (staticLayout == null || fullLayout == null) {
            rebuildLayoutsIfMeasured();
            if (staticLayout == null || fullLayout == null) return;
        }

        int w = getWidth();
        int h = getHeight();
        int padL = getPaddingLeft();
        int padT = getPaddingTop();
        int contentH = h - padT - getPaddingBottom();

        if (scrollingRequested && canScroll) {
            int save = canvas.saveLayer(0f, 0f, w, h, null);
            canvas.clipRect(padL, 0, w - getPaddingRight(), h);

            float cyclePx = fullLayout.getHeight() + loopGapPx;
            float y1 = padT - scrollY;
            canvas.save();
            canvas.translate(padL, y1);
            fullLayout.draw(canvas);
            canvas.restore();

            float y2 = y1 + cyclePx;
            if (y2 < h) {
                canvas.save();
                canvas.translate(padL, y2);
                fullLayout.draw(canvas);
                canvas.restore();
            }

            LinearGradient mask = scrollY > 1f ? maskTopAndBottom : maskBottomOnly;
            if (mask != null) {
                maskPaint.setShader(mask);
                canvas.drawRect(0f, 0f, w, h, maskPaint);
            }
            canvas.restoreToCount(save);
        } else {
            canvas.save();
            canvas.clipRect(padL, padT, w - getPaddingRight(), h - getPaddingBottom());
            canvas.translate(padL, padT);
            staticLayout.draw(canvas);
            canvas.restore();
        }
    }
}
