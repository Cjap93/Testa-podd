package de.danoeh.antennapod.ui.screen.playback.audio;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import androidx.appcompat.widget.AppCompatSeekBar;
import de.danoeh.antennapod.R;
import de.danoeh.antennapod.ui.common.ThemeUtils;

public class SunSeekBar extends AppCompatSeekBar {
    private static final int CURVE_STEPS = 200;
    private static final float TOUCH_DISTANCE_DP = 32;
    private static final float SUN_RADIUS_ARC_DP = 24;
    private static final float SUN_RADIUS_FLAT_DP = 12;

    private final Paint paintRemaining = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintElapsed = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintMarkFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintSun = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float density;
    private final int touchSlop;
    private float[] dividerPos = null;
    private float horizonY = -1;
    private float arcScale = 1;
    private float downX;
    private float downY;

    public SunSeekBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        setBackground(null);
        density = getResources().getDisplayMetrics().density;
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();

        int lineColor = ThemeUtils.getColorFromAttr(context, R.attr.player_on_sky);
        paintElapsed.setColor(lineColor);
        paintElapsed.setStyle(Paint.Style.STROKE);
        paintElapsed.setStrokeCap(Paint.Cap.ROUND);
        paintElapsed.setStrokeWidth(2 * density);
        paintRemaining.set(paintElapsed);
        paintRemaining.setAlpha(110);
        paintRemaining.setPathEffect(new DashPathEffect(new float[]{2 * density, 7 * density}, 0));
        paintMarkFill.setColor(ThemeUtils.getColorFromAttr(context, R.attr.player_sky));
        paintSun.setColor(ThemeUtils.getColorFromAttr(context, R.attr.player_sun));
    }

    public void setHorizon(float horizonY, float arcScale) {
        this.horizonY = horizonY;
        this.arcScale = arcScale;
        invalidate();
    }

    public void setDividerPos(final float[] dividerPos) {
        this.dividerPos = dividerPos == null ? null : dividerPos.clone();
        invalidate();
    }

    float getCurveX(float fraction) {
        return getPaddingLeft() + fraction * (getWidth() - getPaddingLeft() - getPaddingRight());
    }

    float getCurveY(float fraction) {
        float horizon = horizonY < 0 ? getHeight() : horizonY;
        float arcHeight = arcScale * Math.max(0, horizon - (SUN_RADIUS_ARC_DP + 8) * density);
        float fromCenter = 2 * fraction - 1;
        return horizon - arcHeight * (float) Math.sqrt(Math.max(0, 1 - fromCenter * fromCenter));
    }

    private float getNearestFraction(float x, float y) {
        float nearest = 0;
        double nearestDistance = Double.MAX_VALUE;
        for (int i = 0; i <= CURVE_STEPS; i++) {
            float fraction = i / (float) CURVE_STEPS;
            double distance = Math.hypot(getCurveX(fraction) - x, getCurveY(fraction) - y);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = fraction;
            }
        }
        return nearest;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float nearest = getNearestFraction(event.getX(), event.getY());
        float curveX = getCurveX(nearest);
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            double distance = Math.hypot(curveX - event.getX(), getCurveY(nearest) - event.getY());
            if (distance > TOUCH_DISTANCE_DP * density) {
                return false;
            }
            downX = event.getX();
            downY = event.getY();
            if (getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(true);
            }
        } else if (event.getActionMasked() == MotionEvent.ACTION_MOVE && !isPressed()
                && Math.hypot(event.getX() - downX, event.getY() - downY) > touchSlop) {
            dispatchToSeekBar(event, curveX + 3 * touchSlop);
        }
        return dispatchToSeekBar(event, curveX);
    }

    private boolean dispatchToSeekBar(MotionEvent event, float x) {
        MotionEvent mapped = MotionEvent.obtain(event);
        mapped.setLocation(x, event.getY());
        boolean handled = super.onTouchEvent(mapped);
        mapped.recycle();
        return handled;
    }

    @Override
    protected synchronized void onDraw(Canvas canvas) {
        float progress = getMax() == 0 ? 0 : getProgress() / (float) getMax();
        drawCurve(canvas, progress, 1, paintRemaining);
        drawCurve(canvas, 0, progress, paintElapsed);

        if (dividerPos != null) {
            for (float position : dividerPos) {
                if (position > 0 && position < 1) {
                    canvas.drawCircle(getCurveX(position), getCurveY(position), 4 * density, paintMarkFill);
                    canvas.drawCircle(getCurveX(position), getCurveY(position), 4 * density, paintElapsed);
                }
            }
        }

        float radius = SUN_RADIUS_FLAT_DP + arcScale * (SUN_RADIUS_ARC_DP - SUN_RADIUS_FLAT_DP);
        if (isPressed() || isFocused()) {
            radius += 4;
        }
        canvas.drawCircle(getCurveX(progress), getCurveY(progress), radius * density, paintSun);
    }

    private void drawCurve(Canvas canvas, float from, float to, Paint paint) {
        path.rewind();
        path.moveTo(getCurveX(from), getCurveY(from));
        for (int i = 1; i <= CURVE_STEPS; i++) {
            float fraction = from + (to - from) * i / CURVE_STEPS;
            path.lineTo(getCurveX(fraction), getCurveY(fraction));
        }
        canvas.drawPath(path, paint);
    }
}
