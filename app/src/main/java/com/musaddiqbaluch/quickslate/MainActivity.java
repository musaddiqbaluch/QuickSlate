package com.musaddiqbaluch.quickslate;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.view.Window;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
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
import com.google.android.material.snackbar.Snackbar;
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

  private static final String TAG = "QuickSlate";

  static final int DEST_ACCESSIBILITY = 1;
  static final int DEST_APPS = 2;
  static final int DEST_DEFAULT_ASSISTANT = 3;
  static final int DEST_BATTERY = 4;
  static final int DEST_DEVELOPER = 5;
  static final int DEST_ALL_FILES = 6;
  static final int DEST_UNKNOWN_APPS = 7;
  static final int DEST_NOTIFICATIONS = 8;
  static final int DEST_USAGE_ACCESS = 9;
  static final int DEST_DEFAULT_APPS = 10;
  static final int DEST_MODIFY_SETTINGS = 11;
  static final int DEST_OVERLAY = 12;
  static final int DEST_STORAGE = 13;
  static final int DEST_VPN = 14;
  static final int DEST_PRIVACY_SECURITY = 15;
  static final int DEST_SOUND_VIBRATION = 16;
  static final int DEST_DATA_USAGE = 17;
  static final int DEST_ALARMS_REMINDERS = 18;
  static final int DEST_KEYBOARD = 19;
  static final int DEST_DATE_TIME = 20;
  static final int DEST_LANGUAGE = 21;
  static final int DEST_OPEN_BY_DEFAULT = 22;
  static final int DEST_CONTACTLESS_PAYMENTS = 23;
  static final int DEST_ACCOUNTS = 24;

  // Same order in both arrays: view id -> destination
  private static final int[] TILE_IDS = { R.id.tile_accessibility, R.id.tile_apps,
      R.id.tile_default_assistant, R.id.tile_battery, R.id.tile_developer, R.id.tile_all_files,
      R.id.tile_unknown_apps, R.id.tile_notifications, R.id.tile_usage_access,
      R.id.tile_default_apps, R.id.tile_modify_settings, R.id.tile_overlay, R.id.tile_storage,
      R.id.tile_vpn, R.id.tile_privacy_security, R.id.tile_sound_vibration, R.id.tile_data_usage,
      R.id.tile_alarms_reminders, R.id.tile_keyboard, R.id.tile_date_time, R.id.tile_language,
      R.id.tile_open_by_default, R.id.tile_contactless_payments, R.id.tile_accounts };

  private static final int[] TILE_DESTINATIONS = { DEST_ACCESSIBILITY, DEST_APPS,
      DEST_DEFAULT_ASSISTANT, DEST_BATTERY, DEST_DEVELOPER, DEST_ALL_FILES, DEST_UNKNOWN_APPS,
      DEST_NOTIFICATIONS, DEST_USAGE_ACCESS, DEST_DEFAULT_APPS, DEST_MODIFY_SETTINGS, DEST_OVERLAY,
      DEST_STORAGE, DEST_VPN, DEST_PRIVACY_SECURITY, DEST_SOUND_VIBRATION, DEST_DATA_USAGE,
      DEST_ALARMS_REMINDERS, DEST_KEYBOARD, DEST_DATE_TIME, DEST_LANGUAGE, DEST_OPEN_BY_DEFAULT,
      DEST_CONTACTLESS_PAYMENTS, DEST_ACCOUNTS };

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);

    DynamicColors.applyToActivityIfAvailable(this);
    WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

    setContentView(R.layout.activity_main);

    updateSystemBars();
    applyToolbarColor();
    applyInsets();
    bindTiles();
    bindToolbar();
  }

  // Same formula as MaterialToolbarScrollHelper: colorPrimary blended into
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

  private void bindTiles() {
    for (int i = 0; i < TILE_IDS.length; i++) {
      final int destination = TILE_DESTINATIONS[i];
      View tile = findViewById(TILE_IDS[i]);

      tile.setOnClickListener(new View.OnClickListener() {
        @Override
        public void onClick(View view) {
          openSettings(view, destination);
        }
      });
    }
  }

  private void bindToolbar() {
    MaterialToolbar toolbar = findViewById(R.id.toolbar);

    toolbar.setOnMenuItemClickListener(new Toolbar.OnMenuItemClickListener() {
      @Override
      public boolean onMenuItemClick(MenuItem item) {
        if (item.getItemId() == R.id.action_settings) {
          openAppSettings();
          return true;
        }
        return false;
      }
    });
  }

  private void openAppSettings() {
    startActivity(new Intent(this, SettingsActivity.class));
  }

  // Top inset is handled by AppBarLayout (fitsSystemWindows).
  // Sides and bottom are applied to the scrolling content.
    // Insets are received on the root, which always gets them, then applied to the
  // scrolling content as padding and to the Snackbar anchor as bottom margin.
  // Top inset stays with AppBarLayout (fitsSystemWindows).
  private void applyInsets() {
    final View root = findViewById(R.id.main);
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

        // Not consumed: AppBarLayout and other children still receive them.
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

    // true = dark icons (for light surfaces), false = light icons.
    controller.setAppearanceLightStatusBars(isLightSurface);
    controller.setAppearanceLightNavigationBars(isLightSurface);
  }

  /**
   * Opens the screen for a destination. If the device has no such screen (no intent for it,
   * or every launch fails), the same "not supported" message is shown. There is no fallback
   * to the main Settings screen.
   */
  private void openSettings(View anchor, int destination) {
    List<Intent> intents = createSettingsIntents(this, destination);

    for (int i = 0; i < intents.size(); i++) {
      Intent intent = intents.get(i);

      try {
        startActivity(intent);
        Haptics.tap(anchor);
        return;
      } catch (RuntimeException exception) {
        // ActivityNotFound, security or any failure inside the system: try the next one.
        Log.w(TAG, "Could not open settings: " + intent.getAction(), exception);
      }
    }

    showUnsupported(anchor);
  }

    private void showUnsupported(View anchor) {
    Snackbar snackbar = Snackbar.make(
        findViewById(R.id.main), R.string.unsupported_on_device, Snackbar.LENGTH_SHORT);

    // Anchored to a view that sits above the navigation bar, so it never
    // overlaps the 3-button bar or the gesture area.
    snackbar.setAnchorView(R.id.snackbar_anchor);
    snackbar.show();
  }

  /*
   * Shared destination builder. MainActivity and QuickSettingsTiles both use this method.
   * Only the exact screen is returned. An empty list means the device cannot support it.
   */
  static List<Intent> createSettingsIntents(Context context, int destination) {

    List<Intent> intents = new ArrayList<>();

    switch (destination) {

      case DEST_ACCESSIBILITY:
        addAction(intents, Settings.ACTION_ACCESSIBILITY_SETTINGS);
        break;

      case DEST_APPS:
        addAction(intents, Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS);
        addAction(intents, Settings.ACTION_APPLICATION_SETTINGS);
        break;

      case DEST_DEFAULT_ASSISTANT:
        // Digital assistant app screen.
        addAction(intents, Settings.ACTION_VOICE_INPUT_SETTINGS);
        break;

      case DEST_BATTERY:
        addAction(intents, Intent.ACTION_POWER_USAGE_SUMMARY);
        break;

      case DEST_DEVELOPER:
        addAction(intents, Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS);
        break;

      case DEST_ALL_FILES:
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          // System-wide list. Do NOT attach a package URI.
          addAction(intents, Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
        }
        break;

      case DEST_UNKNOWN_APPS:
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          // No package URI: opens the system-wide list.
          addAction(intents, Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
        }
        break;

      case DEST_NOTIFICATIONS:
        // System-wide Notifications settings (not Quick Slate's own).
        // These actions are not public SDK constants, so they are used as strings.
        addAction(intents, "android.settings.NOTIFICATION_SETTINGS");
        addAction(intents, "android.settings.ALL_APPS_NOTIFICATION_SETTINGS");
        break;

      case DEST_USAGE_ACCESS:
        addAction(intents, Settings.ACTION_USAGE_ACCESS_SETTINGS);
        break;

      case DEST_DEFAULT_APPS:
        addAction(intents, Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS);
        break;

      case DEST_MODIFY_SETTINGS:
        // No package URI: opens the system-wide list.
        addAction(intents, Settings.ACTION_MANAGE_WRITE_SETTINGS);
        break;

      case DEST_OVERLAY:
        // No package URI: opens the system-wide list.
        addAction(intents, Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
        break;

      case DEST_STORAGE:
        addAction(intents, Settings.ACTION_INTERNAL_STORAGE_SETTINGS);
        break;

      case DEST_VPN:
        addAction(intents, Settings.ACTION_VPN_SETTINGS);
        break;

      case DEST_PRIVACY_SECURITY:
        addAction(intents, Settings.ACTION_SECURITY_SETTINGS);
        break;

      case DEST_SOUND_VIBRATION:
        addAction(intents, Settings.ACTION_SOUND_SETTINGS);
        break;

      case DEST_DATA_USAGE:
        addAction(intents, Settings.ACTION_DATA_USAGE_SETTINGS);
        break;

      case DEST_ALARMS_REMINDERS:
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          // No package URI: opens the system-wide list.
          addAction(intents, Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
        }
        break;

      case DEST_KEYBOARD:
        // Keyboard switcher popup (needs an activity, so it can't be a plain action).
        intents.add(new Intent(context, KeyboardPickerActivity.class));
        break;

      case DEST_DATE_TIME:
        addAction(intents, Settings.ACTION_DATE_SETTINGS);
        break;

      case DEST_LANGUAGE:
        addAction(intents, Settings.ACTION_LOCALE_SETTINGS);
        break;

      case DEST_OPEN_BY_DEFAULT:
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          addAction(intents, "android.settings.MANAGE_DOMAIN_URLS");
        }
        break;

      case DEST_CONTACTLESS_PAYMENTS:
        if (hasContactlessPayments(context)) {
          addAction(intents, Settings.ACTION_NFC_PAYMENT_SETTINGS);
        }
        break;

      case DEST_ACCOUNTS:
        addAction(intents, Settings.ACTION_SYNC_SETTINGS);
        break;

      default:
        break;
    }

    return intents;
  }

  /** True only if the phone has NFC and supports card emulation (tap and pay). */
  static boolean hasContactlessPayments(Context context) {
    PackageManager pm = context.getPackageManager();
    return pm.hasSystemFeature(PackageManager.FEATURE_NFC)
        && pm.hasSystemFeature(PackageManager.FEATURE_NFC_HOST_CARD_EMULATION);
  }

  private static void addAction(List<Intent> intents, String action) {
    intents.add(new Intent(action));
  }
}