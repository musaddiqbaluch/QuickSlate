package com.musaddiqbaluch.quickslate;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.WindowMetrics;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.divider.MaterialDivider;

import java.util.List;

/**
 * Bottom-aligned information dialog with a fixed header and action button.
 *
 * The dialog window is edge-to-edge (the same approach Material's own
 * BottomSheetDialog uses): the sheet is drawn behind the navigation bar, and
 * the system bar insets are added as bottom padding so the content never sits
 * under the bar. The navigation bar is transparent and its icons follow the
 * sheet color, so the sheet always looks like it continues to the screen edge.
 */
public final class InfoDialog {

    private static final int TABLET_MAX_WIDTH_DP = 600;
    private static final int MAX_CONTENT_HEIGHT_DP = 440;

    private static final float MAX_DIALOG_HEIGHT_FRACTION = 0.94f;
    private static final float DIM_AMOUNT = 0.32f;

    public static final class Section {

        @NonNull
        public final String heading;

        @NonNull
        public final String body;

        public Section(
                @NonNull String heading,
                @NonNull String body) {

            this.heading = heading;
            this.body = body;
        }
    }

    private InfoDialog() {}

    public static boolean show(
            @Nullable Activity activity,
            @DrawableRes int iconRes,
            @NonNull String title,
            @NonNull List<Section> sections,
            @NonNull String buttonText) {

        if (activity == null
                || activity.isFinishing()
                || (Build.VERSION.SDK_INT >= 17 && activity.isDestroyed())) {
            return false;
        }

        try {
            final Context context = activity;

            float density = context.getResources()
                    .getDisplayMetrics().density;

            float fontScale = context.getResources()
                    .getConfiguration().fontScale;

            // Get the usable window dimensions.
            int availableWidth;
            int availableHeight;

            if (Build.VERSION.SDK_INT >= 30) {

                WindowMetrics metrics = activity.getWindowManager()
                        .getCurrentWindowMetrics();

                Insets bars = metrics.getWindowInsets()
                        .getInsetsIgnoringVisibility(
                                WindowInsets.Type.systemBars()
                                        | WindowInsets.Type.displayCutout());

                availableWidth = Math.max(
                        1,
                        metrics.getBounds().width() - bars.left - bars.right
                );

                availableHeight = Math.max(
                        1,
                        metrics.getBounds().height() - bars.top - bars.bottom
                );

            } else {

                android.util.DisplayMetrics metrics =
                        context.getResources().getDisplayMetrics();

                availableWidth = metrics.widthPixels;
                availableHeight = metrics.heightPixels;
            }

            boolean compact =
                    availableHeight / density < 620f
                            || fontScale >= 1.30f;

            final int horizontalPadding = dp(context, compact ? 20 : 24);
            final int topPadding = dp(context, compact ? 8 : 12);
            final int bottomPadding = dp(context, compact ? 12 : 16);

            int maxDialogHeight = (int) (
                    availableHeight * MAX_DIALOG_HEIGHT_FRACTION
            );

            // Reserve enough space for the handle, header and button.
            float fixedContentDp =
                    (compact ? 168f : 198f)
                            + Math.max(0f, fontScale - 1f) * 80f;

            int maxScrollHeight = Math.max(
                    dp(context, 1),
                    Math.min(
                            dp(context, MAX_CONTENT_HEIGHT_DP),
                            maxDialogHeight - dp(context, fixedContentDp)
                    )
            );

            final int sheetColor = resolveThemeColor(
                    context,
                    com.google.android.material.R.attr.colorSurfaceContainerHigh,
                    resolveThemeColor(
                            context,
                            com.google.android.material.R.attr.colorSurface,
                            Color.WHITE
                    )
            );

            final int primaryColor = resolveThemeColor(
                    context,
                    androidx.appcompat.R.attr.colorPrimary,
                    Color.BLACK
            );

            final int onPrimaryColor = resolveThemeColor(
                    context,
                    com.google.android.material.R.attr.colorOnPrimary,
                    Color.WHITE
            );

            // The Material bottom sheet dialog theme gives a full-screen,
            // non-floating, translucent window with the slide-up animation.
            final Dialog dialog = new Dialog(context, resolveSheetTheme(context));

            dialog.setCancelable(true);
            dialog.setCanceledOnTouchOutside(true);

            View view = activity.getLayoutInflater().inflate(
                    R.layout.dialog_info,
                    null
            );

            // Root container.
            LinearLayout foundRoot = view.findViewById(
                    R.id.sheet_root
            );

            if (foundRoot == null && view instanceof LinearLayout) {
                foundRoot = (LinearLayout) view;
            }

            if (foundRoot == null) {
                return false;
            }

            final LinearLayout root = foundRoot;

            root.setPadding(
                    horizontalPadding,
                    topPadding,
                    horizontalPadding,
                    bottomPadding
            );

            // Rounded top corners, matching a modal sheet. The background also
            // fills the area behind the navigation bar.
            GradientDrawable background = new GradientDrawable();
            background.setColor(sheetColor);

            float radius = dp(context, 28);

            background.setCornerRadii(new float[] {
                    radius, radius,
                    radius, radius,
                    0f, 0f,
                    0f, 0f
            });

            root.setBackground(background);
            root.setClipToOutline(true);

            // Header.
            ImageView icon = view.findViewById(
                    R.id.sheet_icon
            );

            TextView heading = view.findViewById(
                    R.id.sheet_title
            );

            icon.setImageResource(iconRes);
            icon.setImageTintList(
                    ColorStateList.valueOf(primaryColor)
            );

            heading.setText(title);
            applyTextStyle(heading,
                    com.google.android.material.R.attr.textAppearanceHeadlineSmall,
                    com.google.android.material.R.attr.colorOnSurface);

            // Scrollable sections.
            LinearLayout container = view.findViewById(
                    R.id.sheet_sections
            );

            for (int i = 0; i < sections.size(); i++) {

                if (i > 0) {
                    MaterialDivider divider =
                            new MaterialDivider(context);

                    container.addView(
                            divider,
                            new LinearLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT
                            )
                    );
                }

                View block = activity.getLayoutInflater().inflate(
                        R.layout.item_info_section,
                        container,
                        false
                );

                TextView sectionHeading = block.findViewById(
                        R.id.section_heading
                );

                TextView sectionBody = block.findViewById(
                        R.id.section_body
                );

                sectionHeading.setText(sections.get(i).heading);
                sectionBody.setText(sections.get(i).body);

                applyTextStyle(sectionHeading,
                        com.google.android.material.R.attr.textAppearanceTitleMedium,
                        com.google.android.material.R.attr.colorOnSurface);
                applyTextStyle(sectionBody,
                        com.google.android.material.R.attr.textAppearanceBodyMedium,
                        com.google.android.material.R.attr.colorOnSurfaceVariant);

                container.addView(block);
            }

            // Apply the maximum height during measurement.
            MaxHeightScrollView scroll = view.findViewById(
                    R.id.sheet_scroll
            );

            scroll.setMaxHeight(maxScrollHeight);
            scroll.setFillViewport(false);
            scroll.setClipToPadding(false);
            scroll.setVerticalScrollBarEnabled(false);
            scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);

            // Fixed bottom action.
            MaterialButton button = view.findViewById(
                    R.id.sheet_button
            );

            button.setText(buttonText);
            button.setAllCaps(false);
            applyTextStyle(button,
                    com.google.android.material.R.attr.textAppearanceLabelLarge,
                    0);
            button.setTextColor(onPrimaryColor);
            button.setBackgroundTintList(
                    ColorStateList.valueOf(primaryColor)
            );

            button.setOnClickListener(
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            dialog.dismiss();
                        }
                    }
            );

            // Full-screen frame: the sheet sits at the bottom, and a tap on the
            // empty area above it dismisses the dialog.
            boolean tablet = context.getResources()
                    .getConfiguration().smallestScreenWidthDp >= 600;
            final boolean fullWidth = !tablet;

            int sheetWidth = tablet
                    ? Math.min(
                            availableWidth,
                            dp(context, TABLET_MAX_WIDTH_DP)
                    )
                    : ViewGroup.LayoutParams.MATCH_PARENT;

            FrameLayout frame = new FrameLayout(context);

            frame.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.cancel();
                }
            });
            frame.setImportantForAccessibility(
                    View.IMPORTANT_FOR_ACCESSIBILITY_NO);

            // Taps on the sheet itself must not reach the frame behind it.
            view.setClickable(true);

            frame.addView(
                    view,
                    new FrameLayout.LayoutParams(
                            sheetWidth,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL
                    )
            );

            // Keep the content clear of the system bars while the sheet
            // background continues behind them.
            ViewCompat.setOnApplyWindowInsetsListener(
                    frame,
                    (v, insets) -> {
                        androidx.core.graphics.Insets bars = insets.getInsets(
                                WindowInsetsCompat.Type.systemBars()
                                        | WindowInsetsCompat.Type.displayCutout());

                        root.setPadding(
                                horizontalPadding + (fullWidth ? bars.left : 0),
                                topPadding,
                                horizontalPadding + (fullWidth ? bars.right : 0),
                                bottomPadding + bars.bottom
                        );

                        return insets;
                    }
            );

            dialog.setContentView(frame);

            applyWindow(dialog.getWindow(), frame, sheetColor);

            dialog.show();

            return true;

        } catch (Exception e) {
            android.util.Log.e(
                    "InfoDialog",
                    "Unable to show information dialog",
                    e
            );

            return false;
        }
    }

    private static void applyWindow(
            @Nullable Window window,
            @NonNull View content,
            int sheetColor) {

        if (window == null) return;

        // Draw edge-to-edge and take over the system bar backgrounds.
        WindowCompat.setDecorFitsSystemWindows(window, false);

        window.addFlags(
                WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS
        );

        window.setBackgroundDrawable(
                new ColorDrawable(Color.TRANSPARENT)
        );

        window.addFlags(
                WindowManager.LayoutParams.FLAG_DIM_BEHIND
        );

        window.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        );

        WindowManager.LayoutParams params =
                window.getAttributes();

        params.dimAmount = DIM_AMOUNT;
        window.setAttributes(params);

        // The sheet color shows through the transparent bars, so no scrim
        // should be drawn over it.
        window.setNavigationBarColor(Color.TRANSPARENT);
        window.setStatusBarColor(Color.TRANSPARENT);

        if (Build.VERSION.SDK_INT >= 29) {
            window.setNavigationBarContrastEnforced(false);
        }

        // Navigation bar icons: dark on a light sheet, light on a dark one.
        boolean lightSheet = ColorUtils.calculateLuminance(sheetColor) > 0.5;

        WindowCompat.getInsetsController(window, content)
                .setAppearanceLightNavigationBars(lightSheet);
    }

    /**
     * Applies a Material 3 type role (sp sizes, weight, line height, tracking)
     * and, optionally, a semantic color role. Pass 0 to keep the color unchanged.
     * Dialog roles: Headline Small (title), Title Medium (section headings),
     * Body Medium (text), Label Large (button).
     */
    private static void applyTextStyle(
            @NonNull TextView view,
            int textAppearanceAttr,
            int colorAttr) {

        Context context = view.getContext();
        TypedValue value = new TypedValue();

        if (context.getTheme().resolveAttribute(textAppearanceAttr, value, true)
                && value.resourceId != 0) {
            view.setTextAppearance(value.resourceId);
        }

        if (colorAttr != 0) {
            view.setTextColor(resolveThemeColor(context, colorAttr, view.getCurrentTextColor()));
        }
    }

    /** The Material bottom sheet dialog theme of the app, with a safe fallback. */
    private static int resolveSheetTheme(@NonNull Context context) {
        TypedValue value = new TypedValue();

        if (context.getTheme().resolveAttribute(
                com.google.android.material.R.attr.bottomSheetDialogTheme,
                value,
                true) && value.resourceId != 0) {
            return value.resourceId;
        }

        return com.google.android.material.R.style.ThemeOverlay_Material3_BottomSheetDialog;
    }

    private static int resolveThemeColor(
            @NonNull Context context,
            int attribute,
            int fallback) {

        TypedValue value = new TypedValue();

        if (context.getTheme().resolveAttribute(
                attribute,
                value,
                true)) {

            if (value.resourceId != 0) {
                try {
                    return androidx.core.content.ContextCompat.getColor(
                            context,
                            value.resourceId
                    );
                } catch (Exception ignored) {
                }
            }

            if (value.type >= TypedValue.TYPE_FIRST_COLOR_INT
                    && value.type <= TypedValue.TYPE_LAST_COLOR_INT) {
                return value.data;
            }
        }

        return fallback;
    }

    private static int dp(
            @NonNull Context context,
            float value) {

        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                context.getResources().getDisplayMetrics()
        );
    }
}
