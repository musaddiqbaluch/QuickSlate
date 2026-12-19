package com.musaddiqbaluch.quickslate;

import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.core.widget.NestedScrollView;

import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.appbar.CollapsingToolbarLayout;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.color.DynamicColors;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.lang.ref.WeakReference;

/**
 * Lets the user pick the USB mode.
 *
 * A tap moves the radio at once and shows the wavy loading bar while the phone
 * applies the change. When the phone confirms, the bar hides. If the phone does
 * not switch, the radio slides back to the mode the phone is really in.
 */
public class UsbModeActivity extends AppCompatActivity implements ShizukuHelper.Presenter {

  private UsbModeList list;
  private View card;
  private TextView caption;
  private LinearProgressIndicator progress;

  // The mode the phone is really in (or NOT_READ / UNKNOWN). The radio can
  // be ahead of it only while a change is in progress.
  private int currentMode = UsbMode.NOT_READ;
  private boolean busy;
  private boolean deviceUnsupported;
  private boolean firstLoad = true;

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);

    DynamicColors.applyToActivityIfAvailable(this);
    WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

    setContentView(R.layout.activity_usb_mode);

    card = findViewById(R.id.usb_mode_card);
    caption = findViewById(R.id.usb_mode_caption);
    progress = findViewById(R.id.usb_mode_progress);

    MaterialToolbar toolbar = findViewById(R.id.toolbar);
    toolbar.setNavigationOnClickListener(view -> finish());

    UsbModeList.configureProgress(this, progress);
    list = new UsbModeList(this, findViewById(R.id.usb_mode_list), this::onModeClicked);

    updateSystemBars();
    applyToolbarColor();
    applyInsets();
    updateCaption();
  }

  @Override
  protected void onResume() {
    super.onResume();
    if (firstLoad) {
      firstLoad = false;
      refresh(true);
    } else if (currentMode != UsbMode.NOT_READ) {
      // The mode may have been changed elsewhere (the tile, the cable). Only
      // re-read when it was known, so Shizuku is never asked again on every return.
      refresh(false);
    }
  }

  private void refresh(boolean announce) {
    if (busy) {
      return;
    }
    setBusy(true);
    UsbActions.readMode(this, this, new Result(this, announce, true));
  }

  private void onModeClicked(@NonNull View row, @NonNull UsbMode mode) {
    if (busy || mode.id == currentMode) {
      return;
    }
    Haptics.tap(row);
    setBusy(true);
    // Move at once; it slides back if the phone does not switch.
    list.setSelected(mode.id, true);
    UsbActions.applyMode(this, this, mode.id, new Result(this, true, false));
  }

  private void setBusy(boolean busy) {
    this.busy = busy;
    if (busy) {
      progress.show();
    } else {
      progress.hide();
    }
  }

  private void onModeKnown(int mode) {
    currentMode = mode;
    setBusy(false);
    list.setSelected(mode, true);
    updateCaption();
  }

  private void onStopped(@StringRes int message, int observedMode, boolean announce,
      boolean reading) {
    if (reading) {
      currentMode = UsbMode.NOT_READ;
      if (message == R.string.usb_mode_device_unsupported) {
        deviceUnsupported = true;
      }
    } else if (observedMode != UsbMode.NOT_READ) {
      currentMode = observedMode;
    }
    setBusy(false);
    // Back to what the phone is really in (nothing selected if unknown).
    list.setSelected(currentMode, true);
    card.setVisibility(deviceUnsupported ? View.GONE : View.VISIBLE);
    updateCaption();

    if (message != 0 && announce) {
      AppSnackbar.show(this, message);
    }
    // Access was just granted in Shizuku: read the real mode now.
    if (message == R.string.shizuku_message_granted) {
      refresh(false);
    }
  }

  private void updateCaption() {
    @StringRes int text;
    if (deviceUnsupported) {
      text = R.string.usb_mode_device_unsupported;
    } else if (currentMode == UsbMode.NOT_READ) {
      text = R.string.usb_mode_caption_needs_shizuku;
    } else if (currentMode == UsbMode.UNKNOWN) {
      text = R.string.usb_mode_caption_unknown;
    } else {
      text = R.string.usb_mode_caption_default;
    }
    caption.setText(text);
  }

  // Holds the screen weakly: a request can outlive it.
  private static final class Result implements UsbActions.ModeCallback {

    private final WeakReference<UsbModeActivity> ref;
    private final boolean announce;
    private final boolean reading;

    Result(UsbModeActivity activity, boolean announce, boolean reading) {
      this.ref = new WeakReference<>(activity);
      this.announce = announce;
      this.reading = reading;
    }

    @Override
    public void onMode(int mode) {
      UsbModeActivity activity = ref.get();
      if (activity != null && !activity.isDestroyed()) {
        activity.onModeKnown(mode);
      }
    }

    @Override
    public void onStopped(@StringRes int message, int observedMode) {
      UsbModeActivity activity = ref.get();
      if (activity != null && !activity.isDestroyed()) {
        activity.onStopped(message, observedMode, announce, reading);
      }
    }
  }

  @Override
  public void showDialog(@NonNull Dialog dialog) {
    if (isFinishing() || isDestroyed()) {
      return;
    }
    try {
      dialog.show();
    } catch (RuntimeException e) {
      // The window disappeared while Shizuku was answering. Nothing to show.
    }
  }

  // Part of the Shizuku presenter contract; UsbActions reports results to the callback.
  @Override
  public void showMessage(@StringRes int message) {
    AppSnackbar.show(this, message);
  }

  // Same lifted-toolbar color as the home screen: colorPrimary blended into
  // colorSurface at 3dp tonal elevation.
  private void applyToolbarColor() {
    int surface = MaterialColors.getColor(this, R.attr.colorSurface, Color.WHITE);
    int primary = MaterialColors.getColor(this, R.attr.colorPrimary, Color.BLACK);

    float elevationDp = 3f;
    float alpha = ((4.5f * (float) Math.log(elevationDp + 1f)) + 2f) / 100f;
    float inverse = 1f - alpha;

    float red = Color.red(primary) * alpha + Color.red(surface) * inverse;
    float green = Color.green(primary) * alpha + Color.green(surface) * inverse;
    float blue = Color.blue(primary) * alpha + Color.blue(surface) * inverse;

    int lifted = Color.rgb(Math.max(0, Math.min(255, (int) (red + 0.5f))),
        Math.max(0, Math.min(255, (int) (green + 0.5f))),
        Math.max(0, Math.min(255, (int) (blue + 0.5f)))) | 0xFF000000;

    AppBarLayout appBar = findViewById(R.id.app_bar);
    appBar.setLiftOnScrollColor(ColorStateList.valueOf(lifted));

    // Hide the Material 3 scrim so only the lift color animates.
    CollapsingToolbarLayout collapsing = findViewById(R.id.collapsing_toolbar);
    collapsing.setContentScrimColor(Color.TRANSPARENT);
    collapsing.setStatusBarScrimColor(Color.TRANSPARENT);
  }

  // Top inset stays with AppBarLayout (fitsSystemWindows); sides and bottom go
  // to the scrolling content, and the Snackbar anchor sits above the nav bar.
  // Display cutouts are included, so the list stays clear of notches and
  // folds in every orientation.
  private void applyInsets() {
    final View root = findViewById(R.id.usb_root);
    final NestedScrollView scroll = findViewById(R.id.content_scroll);
    final View anchor = findViewById(R.id.snackbar_anchor);

    ViewCompat.setOnApplyWindowInsetsListener(root, new OnApplyWindowInsetsListener() {
      @Override
      public WindowInsetsCompat onApplyWindowInsets(View view, WindowInsetsCompat insets) {
        Insets bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());

        scroll.setPadding(bars.left, 0, bars.right, bars.bottom);

        ViewGroup.MarginLayoutParams params =
            (ViewGroup.MarginLayoutParams) anchor.getLayoutParams();
        if (params.bottomMargin != bars.bottom) {
          params.bottomMargin = bars.bottom;
          anchor.setLayoutParams(params);
        }
        return insets;
      }
    });

    ViewCompat.requestApplyInsets(root);
  }

  // Makes status bar and navigation bar icons readable on the current
  // wallpaper-driven surface color (light or dark).
  private void updateSystemBars() {
    Window window = getWindow();

    int surfaceColor = MaterialColors.getColor(this,
        com.google.android.material.R.attr.colorSurface, Color.WHITE);
    boolean isLightSurface = MaterialColors.isColorLight(surfaceColor);

    // Bar colors are ignored from API 35 (edge-to-edge is enforced).
    if (Build.VERSION.SDK_INT < 35) {
      window.setStatusBarColor(Color.TRANSPARENT);
      window.setNavigationBarColor(Color.TRANSPARENT);
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      window.setStatusBarContrastEnforced(false);
      window.setNavigationBarContrastEnforced(false);
    }

    WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(window,
        window.getDecorView());
    controller.setAppearanceLightStatusBars(isLightSurface);
    controller.setAppearanceLightNavigationBars(isLightSurface);
  }
}