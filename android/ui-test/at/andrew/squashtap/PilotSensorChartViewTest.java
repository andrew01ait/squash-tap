package at.andrew.squashtap;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View.MeasureSpec;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34, manifest=Config.NONE, qualifiers="w192dp-h192dp-round-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PilotSensorChartViewTest {
    @Test public void showsMeasuredZeroButDoesNotJoinAcrossGap() {
        Context c = RuntimeEnvironment.getApplication();
        PilotSensorChartView view = new PilotSensorChartView(c, "Two samples; 0 steps",
                new float[]{0, Float.NaN, 0}, new long[]{0, 500, 1000}, 1000, "0:00", "0:01", 0xff8affdc);
        Bitmap bmp = draw(view);
        assertEquals(116, view.getMeasuredHeight());
        assertTrue(count(bmp, 9, 13, 35, 57, 0xff8affdc) > 0);
        assertEquals(0, count(bmp, 57, 65, 20, 72, 0xff8affdc));
        assertEquals("Two samples; 0 steps", view.getContentDescription().toString());
    }

    @Test public void updatesChartInPlaceAndUsesContrastForDarkAccents() {
        Context c = RuntimeEnvironment.getApplication();
        PilotSensorChartView view = new PilotSensorChartView(c, "No samples", new float[]{Float.NaN},
                null, 0, "", "", 0xff000000);
        Bitmap first = draw(view);
        assertEquals(0, count(first, 9, 13, 35, 57, 0xff92e3d2));
        view.update("72 bpm", new float[]{72, 72}, null, 1000, "19:12", "19:12", 0xff000000);
        Bitmap after = draw(view);
        assertTrue(count(after, 9, 13, 35, 57, 0xff92e3d2) > 0);
        assertEquals("72 bpm", view.getContentDescription().toString());
    }

    @Test public void calculatesRatesOnlyBetweenObservedTotalsAndRefusesResets() {
        float n = Float.NaN;
        assertArrayEquals(new float[]{n, 6, 0, n, n, n, 4},
                PilotSensorChartView.rates(new float[]{3, 6, 6, n, 10, 4, 8},
                        new long[]{0, 30000, 45000, 60000, 75000, 90000, 150000}, 150000), .001f);
        assertArrayEquals(new float[]{n, n, n},
                PilotSensorChartView.rates(new float[]{1, 2, 3}, new long[]{0, 0, 60000}, 45000), .001f);
    }

    @Test public void energyUsesBarsForObservedIntervalsAndOptionalReferenceLine() {
        Context c = RuntimeEnvironment.getApplication();
        PilotSensorChartView view = new PilotSensorChartView(c, "Energy in kcal/min", new float[]{0, 3, Float.NaN, 8, 10},
                null, 120000, "19:12", "19:14", 0xff8affdc, true, 4f, "Typical: 4");
        Bitmap bmp = draw(view);
        assertTrue(count(bmp, 15, 30, 45, 70, 0xff8affdc) > 0);
        assertEquals(0, count(bmp, 49, 56, 32, 73, 0xff8affdc));
        assertTrue(count(bmp, 15, 112, 42, 75, 0xffffdb97) > 0);
    }

    private static int count(Bitmap bitmap, int left, int right, int top, int bottom, int color) {
        int count = 0;
        for (int x = left; x < right; x++) for (int y = top; y < bottom; y++) {
            int pixel = bitmap.getPixel(x, y);
            // Dashed subpixel antialiasing can blend a reference stroke with the dark background.
            if (pixel == color || color == 0xffffdb97 && ((pixel >> 16) & 255) > 140
                    && ((pixel >> 8) & 255) > 105 && (pixel & 255) < 160) count++;
        }
        return count;
    }

    private static Bitmap draw(PilotSensorChartView view) {
        view.measure(MeasureSpec.makeMeasureSpec(140, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(120, MeasureSpec.AT_MOST));
        view.layout(0, 0, view.getMeasuredWidth(), view.getMeasuredHeight());
        Bitmap bmp = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bmp));
        return bmp;
    }
}
