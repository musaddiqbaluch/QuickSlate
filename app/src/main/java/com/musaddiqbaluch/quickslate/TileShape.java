
package com.musaddiqbaluch.quickslate;

import android.graphics.Path;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.graphics.shapes.CornerRounding;
import androidx.graphics.shapes.RoundedPolygon;
import androidx.graphics.shapes.RoundedPolygonKt;
import androidx.graphics.shapes.Shapes_androidKt;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public enum TileShape {

    CIRCLE,
    SQUARE,
    SLANTED,
    ARCH,
    FAN,
    ARROW,
    SEMI_CIRCLE,
    OVAL,
    PILL,
    TRIANGLE,
    DIAMOND,
    CLAM_SHELL,
    PENTAGON,
    GEM,
    HEXAGON,
    SUNNY,
    VERY_SUNNY,
    COOKIE_4_SIDED,
    COOKIE_6_SIDED,
    COOKIE_7_SIDED,
    COOKIE_9_SIDED,
    COOKIE_12_SIDED,
    GHOSTISH,
    CLOVER_4_LEAF,
    CLOVER_8_LEAF,
    BURST,
    SOFT_BURST,
    BOOM,
    SOFT_BOOM,
    FLOWER,
    PUFFY,
    PUFFY_DIAMOND,
    PIXEL_CIRCLE,
    PIXEL_TRIANGLE,
    BUN,
    HEART;

    private volatile RoundedPolygon cachedPolygon;

    @NonNull
    public RoundedPolygon getPolygon() {
        RoundedPolygon polygon = cachedPolygon;

        if (polygon == null) {
            synchronized (this) {
                polygon = cachedPolygon;

                if (polygon == null) {
                    polygon = buildPolygon();
                    cachedPolygon = polygon;
                }
            }
        }

        return polygon;
    }

    @NonNull
    public Path toPath(@NonNull Path outPath) {
        return Shapes_androidKt.toPath(getPolygon(), outPath);
    }

    @NonNull
    public static TileShape fromIndex(int index) {
        TileShape[] all = values();

        if (index < 0 || index >= all.length) {
            return SUNNY;
        }

        return all[index];
    }

    @NonNull
    public static TileShape fromName(@Nullable String name) {
        if (name == null || name.trim().isEmpty()) {
            return SUNNY;
        }

        try {
            return valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return SUNNY;
        }
    }

    @NonNull
    private RoundedPolygon buildPolygon() {
        return buildCookie4Sided();
    }

    @NonNull
    private static RoundedPolygon buildCookie4Sided() {
        final float centerX = 0.5f;
        final float centerY = 0.5f;

        final float[] sourceX = {
                1.237f,
                0.500f
        };

        final float[] sourceY = {
                1.236f,
                0.918f
        };

        final CornerRounding[] sourceRounding = {
                new CornerRounding(0.258f, 0f),
                new CornerRounding(0.233f, 0f)
        };

        float[] vertices = new float[16];
        List<CornerRounding> rounding = new ArrayList<>(8);

        int index = 0;

        for (int repeat = 0; repeat < 4; repeat++) {
            double angle = Math.toRadians(repeat * 90.0);

            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);

            for (int point = 0; point < 2; point++) {
                float dx = sourceX[point] - centerX;
                float dy = sourceY[point] - centerY;

                float x = centerX + dx * cos - dy * sin;
                float y = centerY + dx * sin + dy * cos;

                vertices[index++] = x;
                vertices[index++] = y;

                rounding.add(sourceRounding[point]);
            }
        }

        RoundedPolygon polygon = RoundedPolygonKt.RoundedPolygon(
                vertices,
                new CornerRounding(0f, 0f),
                rounding,
                centerX,
                centerY
        );

        return polygon.normalized();
    }
}
