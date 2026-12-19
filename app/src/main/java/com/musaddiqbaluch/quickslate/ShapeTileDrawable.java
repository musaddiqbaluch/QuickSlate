package com.musaddiqbaluch.quickslate;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.AttrRes;
import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.graphics.shapes.Morph;
import androidx.graphics.shapes.RoundedPolygon;
import androidx.graphics.shapes.Shapes_androidKt;

public class ShapeTileDrawable extends Drawable {

    private static final float TARGET_AREA_RATIO = 0.62f;
    private static final float MIN_OPTICAL_SCALE = 0.72f;
    private static final int AREA_SAMPLES = 96;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path unitPath = new Path();
    private final Path scaledPath = new Path();
    private final Matrix matrix = new Matrix();
    private final RectF unitBounds = new RectF();
    private final PathMeasure pathMeasure = new PathMeasure();
    private final float[] samplePos = new float[2];

    private RoundedPolygon currentShape;

    @Nullable
    private Morph morph;

    @Nullable
    private ValueAnimator animator;

    public ShapeTileDrawable(
            @NonNull RoundedPolygon shape,
            @ColorInt int color
    ) {
        currentShape = shape;

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);

        Shapes_androidKt.toPath(shape, unitPath);
        updateScaledPath(getBounds());
    }

    public static int resolveThemeColor(
            @NonNull Context context,
            @AttrRes int attrRes
    ) {
        TypedValue value = new TypedValue();

        if (!context.getTheme().resolveAttribute(attrRes, value, true)) {
            throw new IllegalArgumentException(
                    "Theme attribute not found: " + attrRes
            );
        }

        if (value.resourceId != 0) {
            return context.getColor(value.resourceId);
        }

        return value.data;
    }

    @NonNull
    public RoundedPolygon getShape() {
        return currentShape;
    }

    public void setShape(@NonNull RoundedPolygon shape) {
        cancelAnimation();

        morph = null;
        currentShape = shape;

        Shapes_androidKt.toPath(shape, unitPath);

        updateScaledPath(getBounds());
        invalidateSelf();
    }

    public void morphTo(
            @NonNull RoundedPolygon target,
            long durationMs
    ) {
        if (target == currentShape) {
            return;
        }

        cancelAnimation();

        morph = new Morph(currentShape, target);
        currentShape = target;

        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(Math.max(0L, durationMs));
        animator.setInterpolator(new DecelerateInterpolator());

        animator.addUpdateListener(animation -> {
            Morph currentMorph = morph;

            if (currentMorph == null) {
                return;
            }

            float progress = (float) animation.getAnimatedValue();

            Shapes_androidKt.toPath(
                    currentMorph,
                    progress,
                    unitPath
            );

            updateScaledPath(getBounds());
            invalidateSelf();
        });

        animator.addListener(new AnimatorListenerAdapter() {

            @Override
            public void onAnimationEnd(Animator animation) {
                if (animator == animation) {
                    animator = null;
                }

                morph = null;
            }

            @Override
            public void onAnimationCancel(Animator animation) {
                if (animator == animation) {
                    animator = null;
                }
            }
        });

        animator.start();
    }

    public void setColor(@ColorInt int color) {
        paint.setColor(color);
        invalidateSelf();
    }

    public void cancelAnimation() {
        if (animator != null) {
            ValueAnimator running = animator;
            animator = null;
            running.cancel();
        }

        morph = null;
    }

    @Override
    protected void onBoundsChange(@NonNull Rect bounds) {
        super.onBoundsChange(bounds);
        updateScaledPath(bounds);
    }

    private void updateScaledPath(@NonNull Rect bounds) {

        float viewW = bounds.width();
        float viewH = bounds.height();
        float viewSize = Math.min(viewW, viewH);

        if (viewSize <= 0f) {
            scaledPath.rewind();
            return;
        }

        unitPath.computeBounds(unitBounds, true);

        float maxDim = Math.max(
                unitBounds.width(),
                unitBounds.height()
        );

        if (maxDim <= 0.0001f) {
            scaledPath.rewind();
            return;
        }

        float fitScale = viewSize / maxDim;

        float rawArea = computePathArea(unitPath);

        float areaInFitBox =
                rawArea * fitScale * fitScale /
                (viewSize * viewSize);

        float opticalFactor = 1f;

        if (areaInFitBox > 0.0001f) {
            opticalFactor = (float) Math.sqrt(
                    TARGET_AREA_RATIO / areaInFitBox
            );

            opticalFactor = Math.max(
                    MIN_OPTICAL_SCALE,
                    Math.min(1f, opticalFactor)
            );
        }

        float finalScale = fitScale * opticalFactor;

        matrix.reset();

        matrix.postTranslate(
                -unitBounds.centerX(),
                -unitBounds.centerY()
        );

        matrix.postScale(finalScale, finalScale);

        matrix.postTranslate(
                bounds.exactCenterX(),
                bounds.exactCenterY()
        );

        unitPath.transform(matrix, scaledPath);
    }

    private float computePathArea(@NonNull Path path) {

        pathMeasure.setPath(path, true);

        float length = pathMeasure.getLength();

        if (length <= 0f) {
            return 0f;
        }

        double sum = 0.0;

        float firstX = 0f;
        float firstY = 0f;
        float prevX = 0f;
        float prevY = 0f;

        for (int i = 0; i < AREA_SAMPLES; i++) {

            float distance = length * i / AREA_SAMPLES;

            if (!pathMeasure.getPosTan(distance, samplePos, null)) {
                continue;
            }

            float x = samplePos[0];
            float y = samplePos[1];

            if (i == 0) {
                firstX = x;
                firstY = y;
            } else {
                sum += (double) prevX * y
                        - (double) x * prevY;
            }

            prevX = x;
            prevY = y;
        }

        sum += (double) prevX * firstY
                - (double) firstX * prevY;

        return (float) (Math.abs(sum) * 0.5);
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        canvas.drawPath(scaledPath, paint);
    }

    @Override
    public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(
            @Nullable ColorFilter colorFilter
    ) {
        paint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}