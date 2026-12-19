package com.musaddiqbaluch.quickslate;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.widget.FrameLayout;
import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.musaddiqbaluch.quickslate.R;

public class ShapeTileView extends FrameLayout {
    private final ShapeTileDrawable shapeDrawable;

    public ShapeTileView(@NonNull Context context) {
        this(context, null);
    }

    public ShapeTileView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public ShapeTileView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);

        TileShape shape = TileShape.CIRCLE;
        int color = ShapeTileDrawable.resolveThemeColor(
                context, androidx.appcompat.R.attr.colorPrimary
        );

        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.ShapeTileView);
            shape = TileShape.fromIndex(a.getInt(R.styleable.ShapeTileView_tileShape, 0));
            color = a.getColor(R.styleable.ShapeTileView_tileShapeColor, color);
            a.recycle();
        }

        shapeDrawable = new ShapeTileDrawable(shape.getPolygon(), color);
        setBackground(shapeDrawable);
    }

    public void setTileShape(@NonNull TileShape shape) {
        shapeDrawable.setShape(shape.getPolygon());
    }

    public void morphTileShape(@NonNull TileShape target, long durationMs) {
        shapeDrawable.morphTo(target.getPolygon(), durationMs);
    }

    public void setTileShapeColor(@ColorInt int color) {
        shapeDrawable.setColor(color);
    }

    @Override
    protected void onDetachedFromWindow() {
        shapeDrawable.cancelAnimation();
        super.onDetachedFromWindow();
    }
}