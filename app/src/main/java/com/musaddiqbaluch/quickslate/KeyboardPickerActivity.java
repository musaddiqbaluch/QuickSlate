package com.musaddiqbaluch.quickslate;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Window;
import android.view.inputmethod.InputMethodManager;

import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/** Invisible activity that shows Android's keyboard switcher, then closes. */
public class KeyboardPickerActivity extends Activity {

  // Lets the Quick Settings panel finish collapsing before asking for the picker.
  private static final long SHOW_DELAY_MS = 350L;
  // Safety: close if the picker never took focus (it was ignored).
  private static final long NO_PICKER_TIMEOUT_MS = 2500L;

  private final Handler handler = new Handler(Looper.getMainLooper());

  private boolean requested;
  private boolean pickerOpened;

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);

    Window window = getWindow();

    // Edge-to-edge, same as the other screens: bars stay transparent.
    WindowCompat.setDecorFitsSystemWindows(window, false);
    window.setStatusBarColor(Color.TRANSPARENT);
    window.setNavigationBarColor(Color.TRANSPARENT);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      window.setStatusBarContrastEnforced(false);
      window.setNavigationBarContrastEnforced(false);
    }

    // Match the icon color of the screen underneath (status and navigation bar).
    int nightMode = getResources().getConfiguration().uiMode
        & Configuration.UI_MODE_NIGHT_MASK;
    boolean isLightTheme = nightMode != Configuration.UI_MODE_NIGHT_YES;

    WindowInsetsControllerCompat controller =
        WindowCompat.getInsetsController(window, window.getDecorView());
    controller.setAppearanceLightStatusBars(isLightTheme);
    controller.setAppearanceLightNavigationBars(isLightTheme);

    disableTransitions();
  }

  @Override
  public void onWindowFocusChanged(boolean hasFocus) {
    super.onWindowFocusChanged(hasFocus);

    if (hasFocus) {
      if (!requested) {
        requested = true;

        handler.postDelayed(new Runnable() {
          @Override
          public void run() {
            showPicker();
          }
        }, SHOW_DELAY_MS);

        handler.postDelayed(new Runnable() {
          @Override
          public void run() {
            if (!pickerOpened) {
              finish();
            }
          }
        }, SHOW_DELAY_MS + NO_PICKER_TIMEOUT_MS);

      } else if (pickerOpened) {
        // Focus came back: the picker was dismissed.
        finish();
      }
    } else if (requested) {
      // Focus left: the picker window is on screen.
      pickerOpened = true;
    }
  }

  private void showPicker() {
    if (isFinishing()) {
      return;
    }
    InputMethodManager imm =
        (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
    if (imm != null) {
      imm.showInputMethodPicker();
    }
  }

  @Override
  protected void onDestroy() {
    handler.removeCallbacksAndMessages(null);
    super.onDestroy();
  }

  @Override
  public void finish() {
    super.finish();
    disableTransitions();
  }

  @SuppressWarnings("deprecation")
  private void disableTransitions() {
    if (Build.VERSION.SDK_INT >= 34) {
      overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0);
      overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0);
    } else {
      overridePendingTransition(0, 0);
    }
  }
}