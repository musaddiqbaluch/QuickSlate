package com.musaddiqbaluch.quickslate;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;

import com.google.android.material.animation.AnimationUtils;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.radiobutton.MaterialRadioButton;

import java.util.ArrayList;
import java.util.List;

/**
 * The USB mode rows, shared by the USB screen and the tile dialog so both look and move the same. Selecting a mode only touches the two rows that change (the radio animates by itself, the round icon fades between its two colors), so a change is smooth and nothing else is redrawn.
 */
final class UsbModeList {

  interface Listener {
    void onModeClicked(@NonNull View row, @NonNull UsbMode mode);
  }

  private static final long COLOR_ANIMATION_MS = 250L;
  private static final ArgbEvaluator EVALUATOR = new ArgbEvaluator();

  private final Context context;
  private final List<UsbMode> modes;
  private final List<Row> rows = new ArrayList<>();

  private final int idleBackground;
  private final int idleForeground;
  private final int selectedBackground;
  private final int selectedForeground;

  UsbModeList(@NonNull Context themedContext, @NonNull LinearLayout container,
      @NonNull final Listener listener) {
    context = themedContext;
    modes = UsbMode.getSupported(themedContext);

    idleBackground = color(R.attr.colorSecondaryContainer);
    idleForeground = color(R.attr.colorOnSecondaryContainer);
    selectedBackground = color(R.attr.colorPrimary);
    selectedForeground = color(R.attr.colorOnPrimary);

    LayoutInflater inflater = LayoutInflater.from(themedContext);
    for (int i = 0; i < modes.size(); i++) {
      final UsbMode mode = modes.get(i);
      View view = inflater.inflate(R.layout.item_usb_mode, container, false);
      view.setOnClickListener(v -> listener.onModeClicked(v, mode));

      container.addView(view);
      rows.add(new Row(mode, view));

      if (i < modes.size() - 1) {
        container.addView(createDivider());
      }
    }
  }

  /**
   * Shows which mode is selected: pass UsbMode.NOT_READ or UsbMode.UNKNOWN to select none.
   */
  void setSelected(int modeId, boolean animate) {
    for (Row row : rows) {
      row.setSelected(row.mode.id == modeId, animate);
    }
  }

  /** The wave is configured here so the app screen and the dialog match. */
  static void configureProgress(@NonNull Context context,
      @NonNull LinearProgressIndicator progress) {
    Resources res = context.getResources();
    int wavelength = res.getDimensionPixelSize(R.dimen.usb_mode_wavelength);
    progress.setWaveAmplitude(res.getDimensionPixelSize(R.dimen.usb_mode_wave_amplitude));
    progress.setWavelengthIndeterminate(wavelength);
    progress.setWavelengthDeterminate(wavelength);
    progress.setWaveSpeed(res.getDimensionPixelSize(R.dimen.usb_mode_wave_speed));
  }

  private int color(int attr) {
    return MaterialColors.getColor(context, attr, Color.GRAY);
  }

  @NonNull
  private View createDivider() {
    Resources res = context.getResources();
    View divider = new FadingDivider(context);
    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        res.getDimensionPixelSize(R.dimen.usb_mode_divider_height));
    int margin = res.getDimensionPixelSize(R.dimen.usb_mode_divider_margin);
    params.setMarginStart(margin);
    params.setMarginEnd(margin);
    divider.setLayoutParams(params);
    divider.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    return divider;
  }

  private final class Row {

    final UsbMode mode;
    private final View view;
    private final View bubble;
    private final ImageView icon;
    private final MaterialRadioButton radio;

    private boolean selected;
    private float fraction;
    private ValueAnimator animator;

    Row(@NonNull UsbMode mode, @NonNull View view) {
      this.mode = mode;
      this.view = view;
      bubble = view.findViewById(R.id.usb_mode_bubble);
      icon = view.findViewById(R.id.usb_mode_icon);
      radio = view.findViewById(R.id.usb_mode_radio);

      ((TextView) view.findViewById(R.id.usb_mode_title)).setText(mode.label);
      icon.setImageResource(mode.icon);

      apply(0f);
      describe();
    }

    void setSelected(boolean selected, boolean animate) {
      if (this.selected == selected) {
        return;
      }
      this.selected = selected;
      radio.setChecked(selected);
      describe();

      float target = selected ? 1f : 0f;
      if (animator != null) {
        animator.cancel();
      }
      if (!animate) {
        apply(target);
        return;
      }
      animator = ValueAnimator.ofFloat(fraction, target);
      animator.setDuration(COLOR_ANIMATION_MS);
      animator.setInterpolator(AnimationUtils.FAST_OUT_SLOW_IN_INTERPOLATOR);
      animator.addUpdateListener(a -> apply((float) a.getAnimatedValue()));
      animator.start();
    }

    private void apply(float f) {
      fraction = f;
      int background = (int) EVALUATOR.evaluate(f, idleBackground, selectedBackground);
      int foreground = (int) EVALUATOR.evaluate(f, idleForeground, selectedForeground);
      bubble.setBackgroundTintList(ColorStateList.valueOf(background));
      icon.setImageTintList(ColorStateList.valueOf(foreground));
    }

    private void describe() {
      ViewCompat.setStateDescription(view, context
          .getString(selected ? R.string.usb_mode_selected : R.string.usb_mode_not_selected));
    }
  }
}