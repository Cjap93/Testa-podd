package de.danoeh.antennapod.ui.screen.playback.audio;

import android.content.Context;
import android.os.SystemClock;
import android.view.ContextThemeWrapper;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import androidx.test.core.app.ApplicationProvider;
import de.danoeh.antennapod.R;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
public class SunSeekBarTest {
    private static final int WIDTH = 400;
    private static final int HEIGHT = 500;
    private static final int HORIZON = 300;
    private SunSeekBar seekBar;

    @Before
    public void setUp() {
        Context context = new ContextThemeWrapper(ApplicationProvider.getApplicationContext(),
                R.style.Theme_AntennaPod_Light);
        seekBar = new SunSeekBar(context, null);
        seekBar.setPadding(40, 0, 40, 0);
        seekBar.setMax(500);
        FrameLayout parent = new FrameLayout(context);
        parent.addView(seekBar, WIDTH, HEIGHT);
        parent.measure(View.MeasureSpec.makeMeasureSpec(WIDTH, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(HEIGHT, View.MeasureSpec.EXACTLY));
        parent.layout(0, 0, WIDTH, HEIGHT);
        seekBar.setHorizon(HORIZON, 1);
    }

    @Test
    public void sunRisesAndSetsOnHorizon() {
        assertEquals(HORIZON, seekBar.getCurveY(0), 0.5f);
        assertEquals(HORIZON, seekBar.getCurveY(1), 0.5f);
        assertTrue(seekBar.getCurveY(0.5f) < HORIZON / 2f);
        seekBar.setHorizon(HORIZON, 0);
        assertEquals(HORIZON, seekBar.getCurveY(0.5f), 0.5f);
    }

    @Test
    public void touchesAwayFromCurveReachTheCover() {
        assertFalse(touch(MotionEvent.ACTION_DOWN, WIDTH / 2f, HORIZON - 50));
        assertFalse(touch(MotionEvent.ACTION_DOWN, WIDTH / 2f, HORIZON + 100));
        assertEquals(0, seekBar.getProgress());
    }

    @Test
    public void sunCanBeDraggedAlongTheCurve() {
        assertTrue(touchCurve(MotionEvent.ACTION_DOWN, 0));
        for (int i = 1; i <= 15; i++) {
            touchCurve(MotionEvent.ACTION_MOVE, i * 0.05f);
        }
        assertTrue(seekBar.isPressed());
        touchCurve(MotionEvent.ACTION_UP, 0.75f);
        assertFalse(seekBar.isPressed());
        assertEquals(375, seekBar.getProgress(), 3);
    }

    private boolean touchCurve(int action, float fraction) {
        return touch(action, seekBar.getCurveX(fraction), seekBar.getCurveY(fraction));
    }

    private boolean touch(int action, float x, float y) {
        long now = SystemClock.uptimeMillis();
        MotionEvent event = MotionEvent.obtain(now, now, action, x, y, 0);
        boolean handled = seekBar.onTouchEvent(event);
        event.recycle();
        return handled;
    }
}
