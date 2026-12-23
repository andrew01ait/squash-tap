package at.andrew.squashtap;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;

import java.text.NumberFormat;

/** A watch-sized, read-only view over elapsed time. Drawn values never fill unobserved gaps. */
final class PilotSensorChartView extends View {
    private static final int PLATE = 0xff141e2b;
    private static final int GRID = 0xff54647b;
    private static final int INK = 0xffdde7f4;
    private static final int REFERENCE = 0xffffdb97;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF plate = new RectF();
    private final DashPathEffect referenceDash;
    private float[] values;
    private long[] elapsedMillis;
    private long durationMillis;
    private int accentColor;
    private String startLabel;
    private String endLabel;
    private String referenceLabel;
    private boolean rateBars;
    private float referenceValue;
    private float low;
    private float high;
    private String lowLabel;
    private String highLabel;
    private boolean hasObservations;
    private long[] setEnds=new long[0];
    private int[] setNumbers=new int[0];

    void setPeriodEnds(java.util.SortedMap<Integer,Long> ends){
        setEnds=new long[ends.size()];setNumbers=new int[ends.size()];int i=0;
        for(java.util.Map.Entry<Integer,Long> end:ends.entrySet()){
            setEnds[i]=end.getValue();setNumbers[i]=end.getKey()+1;i++;
        }
        invalidate();
    }

    PilotSensorChartView(Context context, String a11yDescription, float[] samples, long[] elapsedMillis,
            long durationMillis, String startLabel, String endLabel, int accentColor) {
        this(context, a11yDescription, samples, elapsedMillis, durationMillis, startLabel, endLabel,
                accentColor, false, Float.NaN, null);
    }

    /**
     * Samples and times must refer to identical buckets, with NaN for breaks/missing data. Pass
     * null times for equal spacing. In bar mode input values are cumulative in the title unit,
     * so referenceValue, if finite, is in that unit per minute.
     * Labels are already localized by the caller, including the optional match-start clock time.
     */
    PilotSensorChartView(Context context, String a11yDescription, float[] samples, long[] elapsedMillis,
            long durationMillis, String startLabel, String endLabel, int accentColor, boolean rateBars,
            float referenceValue, String referenceLabel) {
        super(context);
        referenceDash = new DashPathEffect(new float[]{dp(4), dp(3)}, 0f);
        textPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        update(a11yDescription, samples, elapsedMillis, durationMillis, startLabel, endLabel,
                accentColor, rateBars, referenceValue, referenceLabel);
    }

    /** Updates data in place without replacing the accessible node or changing its geometry. */
    void update(String a11yDescription, float[] samples, long[] elapsedMillis, long durationMillis,
            String startLabel, String endLabel, int accentColor) {
        update(a11yDescription, samples, elapsedMillis, durationMillis, startLabel, endLabel,
                accentColor, false, Float.NaN, null);
    }

    void update(String a11yDescription, float[] samples, long[] elapsedMillis, long durationMillis,
            String startLabel, String endLabel, int accentColor, boolean rateBars,
            float referenceValue, String referenceLabel) {
        if (elapsedMillis != null && elapsedMillis.length != samples.length) {
            throw new IllegalArgumentException("Expected one elapsed time per sample");
        }
        this.elapsedMillis = elapsedMillis == null ? null : elapsedMillis.clone();
        this.durationMillis = Math.max(0, durationMillis);
        this.values = rateBars ? rates(samples, this.elapsedMillis, this.durationMillis) : samples.clone();
        this.startLabel = startLabel == null ? "" : startLabel;
        this.endLabel = endLabel == null ? "" : endLabel;
        this.accentColor = contrastColor(accentColor);
        this.rateBars = rateBars;
        this.referenceValue = referenceValue;
        this.referenceLabel = referenceLabel == null ? "" : referenceLabel;
        float min = Float.POSITIVE_INFINITY;
        float max = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < values.length; i++) {
            if (!observed(values, this.elapsedMillis, this.durationMillis, i)) continue;
            min = Math.min(min, values[i]);
            max = Math.max(max, values[i]);
        }
        hasObservations = Float.isFinite(min) && Float.isFinite(max);
        if (hasObservations && Float.isFinite(referenceValue)) {
            min = Math.min(min, referenceValue);
            max = Math.max(max, referenceValue);
        }
        // Rates have a real zero baseline even when the lowest observed interval is above zero.
        low = rateBars && hasObservations ? Math.min(0f, min) : min;
        high = max;
        NumberFormat labels = NumberFormat.getNumberInstance(getResources().getConfiguration().getLocales().get(0));
        labels.setMaximumFractionDigits(Math.max(Math.abs(min), Math.abs(max)) < 5f ? 3 : 1);
        lowLabel = Float.isFinite(low) ? labels.format(low) : "";
        highLabel = Float.isFinite(high) ? labels.format(high) : "";
        if (!TextUtils.equals(getContentDescription(), a11yDescription)) setContentDescription(a11yDescription);
        invalidate();
    }

    /** Rate for the preceding interval only when both endpoint totals were observed. */
    static float[] rates(float[] samples, long[] elapsed, long duration) {
        float[] result = new float[samples.length];
        java.util.Arrays.fill(result, Float.NaN);
        for (int right = 1; right < samples.length; right++) {
            int left = right - 1;
            if (!observed(samples, elapsed, duration, left) || !observed(samples, elapsed, duration, right)) continue;
            double intervalMs = time(elapsed, duration, samples.length, right)
                    - time(elapsed, duration, samples.length, left);
            double delta = (double)samples[right] - samples[left];
            if (intervalMs <= 0 || delta < 0 || samples[left] < 0) continue;
            float rate = (float)(delta * 60000.0 / intervalMs);
            if (Float.isFinite(rate)) result[right] = rate;
        }
        return result;
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private static boolean observed(float[] values, long[] elapsed, long duration, int index) {
        return Float.isFinite(values[index]) && (elapsed == null
                || (elapsed[index] >= 0 && elapsed[index] <= duration));
    }

    private static double time(long[] elapsed, long duration, int size, int index) {
        return elapsed != null ? elapsed[index] : size <= 1 ? 0.0 : (double)index * duration / (size - 1);
    }

    private float progress(int index) {
        return durationMillis <= 0 ? 0f
                : (float)(time(elapsedMillis, durationMillis, values.length, index) / durationMillis);
    }

    private float ordinate(float value, float top, float bottom) {
        if (high == low) return rateBars ? bottom : (top + bottom) / 2f;
        return bottom - (bottom - top) * (float)(((double)value - low) / ((double)high - low));
    }

    private static int contrastColor(int argb) {
        int opaque = argb | 0xff000000;
        double contrast = (luminance(opaque) + .05) / (luminance(PLATE) + .05);
        return contrast >= 4.5 ? opaque : 0xff92e3d2;
    }

    private static double luminance(int color) {
        return .2126 * linear((color >>> 16) & 255) + .7152 * linear((color >>> 8) & 255)
                + .0722 * linear(color & 255);
    }

    private static double linear(int component) {
        double s = component / 255.0;
        return s <= .04045 ? s / 12.92 : Math.pow((s + .055) / 1.055, 2.4);
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int width = Math.round(dp(180)) + getPaddingLeft() + getPaddingRight();
        int height = Math.round(dp(116)) + getPaddingTop() + getPaddingBottom();
        setMeasuredDimension(resolveSize(width, widthSpec), resolveSize(height, heightSpec));
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float start = getPaddingLeft();
        float end = getWidth() - getPaddingRight();
        float top = getPaddingTop();
        float bottom = getHeight() - getPaddingBottom();
        if (end - start < dp(50) || bottom - top < dp(60)) return;
        plate.set(start, top, end, bottom);
        paint.setColor(PLATE);
        canvas.drawRoundRect(plate, dp(12), dp(12), paint);
        textPaint.setColor(INK);
        textPaint.setTextSize(dp(11) * Math.max(1f, Math.min(1.6f, getResources().getConfiguration().fontScale)));
        Paint.FontMetrics metrics = textPaint.getFontMetrics();
        float pad = dp(10);
        float left = start + pad;
        float labelRight = end - pad;
        float yBudget = Math.min((end - start) * .32f,
                Math.max(textPaint.measureText(lowLabel), textPaint.measureText(highLabel)));
        float right = labelRight - (yBudget > 0 ? yBudget + dp(7) : 0);
        float lineHeight = metrics.descent - metrics.ascent;
        boolean reference = hasObservations && Float.isFinite(referenceValue);
        boolean hasReferenceLabel = reference && !referenceLabel.isEmpty();
        float plotTop = top + Math.max(pad, -metrics.ascent * .6f + dp(3))
                + (hasReferenceLabel ? lineHeight + dp(1) : 0f)
                + (setEnds.length>0 ? lineHeight : 0f);
        float plotBottom = bottom - pad - lineHeight - dp(5);
        if (right <= left || plotBottom <= plotTop) return;
        paint.setColor(GRID);
        paint.setStrokeWidth(dp(1));
        canvas.drawLine(left, plotTop, right, plotTop, paint);
        canvas.drawLine(left, plotBottom, right, plotBottom, paint);
        drawPeriodEnds(canvas,left,right,plotTop,plotBottom);
        drawValues(canvas, left, right, plotTop, plotBottom);
        if (reference) {
            float y = ordinate(referenceValue, plotTop, plotBottom);
            paint.setColor(REFERENCE);
            paint.setStrokeWidth(dp(1.1f));
            paint.setPathEffect(referenceDash);
            canvas.drawLine(left, y, right, y, paint);
            paint.setPathEffect(null);
        }
        if (hasReferenceLabel) {
            textPaint.setColor(REFERENCE);
            drawLabel(canvas, referenceLabel, left, top + dp(5) - metrics.ascent, labelRight - left, false);
            textPaint.setColor(INK);
        }

        float yLabelAdjust = (metrics.ascent + metrics.descent) / 2f;
        if (high == low) {
            drawLabel(canvas, highLabel, labelRight, ordinate(high, plotTop, plotBottom) - yLabelAdjust, yBudget, true);
        } else {
            drawLabel(canvas, highLabel, labelRight, plotTop - yLabelAdjust, yBudget, true);
            drawLabel(canvas, lowLabel, labelRight, plotBottom - yLabelAdjust, yBudget, true);
        }
        float axisBaseline = bottom - pad - metrics.descent;
        float xBudget = (labelRight - left - dp(8)) / 2f;
        drawLabel(canvas, startLabel, left, axisBaseline, xBudget, false);
        drawLabel(canvas, endLabel, labelRight, axisBaseline, xBudget, true);
    }

    private void drawPeriodEnds(Canvas canvas,float left,float right,float top,float bottom){
        if(durationMillis<=0||setEnds.length==0)return;
        float lastLabel=left-dp(4);
        paint.setColor(0xff9aaac0);
        paint.setStrokeWidth(dp(1));
        paint.setPathEffect(referenceDash);
        for(int i=0;i<setEnds.length;i++){
            if(setEnds[i]<=0||setEnds[i]>durationMillis)continue;
            float x=left+(right-left)*((float)setEnds[i]/durationMillis);
            canvas.drawLine(x,top,x,bottom,paint);
            String label=Integer.toString(setNumbers[i]);
            float w=textPaint.measureText(label);
            float start=Math.max(left,Math.min(x-w/2,right-w));
            if(start>=lastLabel+dp(3)){
                drawLabel(canvas,label,start,top-dp(3),w+dp(1),false);
                lastLabel=start+w;
            }
        }
        paint.setPathEffect(null);
    }

    private void drawValues(Canvas canvas, float left, float right, float top, float bottom) {
        paint.setColor(accentColor);
        paint.setStrokeWidth(dp(2));
        paint.setStrokeCap(Paint.Cap.ROUND);
        float prevX = 0, prevY = 0;
        boolean prevValid = false;
        for (int i = 0; i < values.length; i++) {
            if (!observed(values, elapsedMillis, durationMillis, i)) {
                prevValid = false;
                continue;
            }
            float x = left + (right - left) * progress(i);
            float y = ordinate(values[i], top, bottom);
            if (rateBars) {
                if (i == 0) continue;
                float barLeft = left + (right - left) * progress(i - 1);
                float gap = Math.min(dp(1), (x - barLeft) * .12f);
                if (x > barLeft) canvas.drawRect(barLeft + gap, Math.min(y, bottom - dp(1)), x - gap, bottom, paint);
            } else {
                if (prevValid && x >= prevX) canvas.drawLine(prevX, prevY, x, y, paint);
                canvas.drawCircle(x, y, dp(2.1f), paint);
            }
            prevX = x;
            prevY = y;
            prevValid = true;
        }
    }

    private void drawLabel(Canvas canvas, String label, float x, float baseline, float maxWidth, boolean right) {
        if (label.isEmpty() || maxWidth <= 0) return;
        String fitted = TextUtils.ellipsize(label, textPaint, maxWidth, TextUtils.TruncateAt.END).toString();
        textPaint.setTextAlign(right ? Paint.Align.RIGHT : Paint.Align.LEFT);
        canvas.drawText(fitted, x, baseline, textPaint);
    }
}
