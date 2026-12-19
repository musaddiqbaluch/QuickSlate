package com.musaddiqbaluch.quickslate;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.view.View;

import androidx.annotation.NonNull;

import com.google.android.material.color.MaterialColors;

/**
 * A 1dp divider that fades out at both ends: it is fully transparent at the
 * edges, reaches full color at 40% of the width and stays solid until 60%.
 * The color is the theme's outline variant, so it follows light, dark and
 * wallpaper colors.
 */
final class FadingDivider extends View {

    private static final float[] STOPS = {0f, 0.4f, 0.6f, 1f};

    private final Paint paint = new Paint();

    FadingDivider(@NonNull Context context) {
        super(context);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        int color = MaterialColors.getColor(this,
                com.google.android.material.R.attr.colorOutlineVariant, Color.GRAY);
        // Same RGB at alpha 0, so the fade has no dark fringe.
        int clear = color & 0x00FFFFFF;
        paint.setShader(new LinearGradient(0f, 0f, w, 0f,
                new int[] {clear, color, color, clear}, STOPS, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        canvas.drawRect(0f, 0f, getWidth(), getHeight(), paint);
    }
}
