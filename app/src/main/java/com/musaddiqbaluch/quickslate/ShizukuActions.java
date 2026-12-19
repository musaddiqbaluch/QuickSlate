package com.musaddiqbaluch.quickslate;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * The Shizuku-powered tile actions (pure Shizuku, no extra manifest permissions).
 */
public final class ShizukuActions {

    private static final String TAG = "ShizukuActions";

    static final int STAY_AWAKE_TIMEOUT_MS = Integer.MAX_VALUE;
    private static final int STAY_AWAKE_MIN_TIMEOUT_MS = 60 * 60 * 1000;
    private static final int FALLBACK_SCREEN_TIMEOUT_MS = 60000;
    private static final int MIN_VALID_SCREEN_TIMEOUT_MS = 1000;

    private static final String PREFS_NAME = "quick_slate_state";
    private static final String KEY_USER_SCREEN_TIMEOUT = "previous_screen_off_timeout";
    private static final String KEY_STAY_AWAKE_ACTIVE = "stay_awake_active";

    private static boolean sToggleInFlight;

    private ShizukuActions() {
    }

    public static boolean isToggleInFlight() {
        return sToggleInFlight;
    }

    public static boolean isStayAwakeEnabled(@NonNull Context context) {
        int current = getScreenOffTimeout(context);
        if (current >= STAY_AWAKE_MIN_TIMEOUT_MS) {
            return true;
        }
        if (!sToggleInFlight && isActive(context) && current == getSavedScreenTimeout(context)) {
            setActive(context, false);
        }
        return false;
    }

    public static void toggleStayAwake(@NonNull Context context,
                                       @NonNull ShizukuHelper.Presenter presenter,
                                       @Nullable Runnable onChanged) {
        if (sToggleInFlight) {
            return;
        }
        sToggleInFlight = true;

        final Context appContext = context.getApplicationContext();
        final WeakReference<ShizukuHelper.Presenter> presenterRef = new WeakReference<>(presenter);

        ShizukuHelper.ensureReady(context, new ShizukuHelper.Presenter() {
            @Override
            public void showDialog(@NonNull Dialog dialog) {
                sToggleInFlight = false;
                ShizukuHelper.Presenter p = presenterRef.get();
                if (p != null) {
                    p.showDialog(dialog);
                }
            }

            @Override
            public void showMessage(@StringRes int message) {
                sToggleInFlight = false;
                report(presenterRef, message);
            }
        }, () -> {
            if (!isStayAwakeEnabled(appContext)) {
                turnOn(appContext, presenterRef, onChanged);
            } else {
                turnOff(appContext, presenterRef, onChanged);
            }
        });
    }

    private static void turnOn(final Context appContext,
                               final WeakReference<ShizukuHelper.Presenter> presenterRef,
                               @Nullable final Runnable onChanged) {
        final boolean wasActive = isActive(appContext);
        final int current = getScreenOffTimeout(appContext);

        if (!wasActive && isValidUserTimeout(current)) {
            saveScreenTimeout(appContext, current);
        }
        setActive(appContext, true);

        Log.i(TAG, "Stay awake on: wasActive=" + wasActive + " current=" + current
                + " saved=" + getSavedScreenTimeout(appContext));

        ShizukuShell.enableStayAwake(appContext, (result, previousTimeoutMs) -> {
            sToggleInFlight = false;
            if (result != ShizukuShell.RESULT_OK) {
                Log.w(TAG, "Stay awake on failed, result=" + result);
                if (!wasActive) {
                    setActive(appContext, false);
                }
                report(presenterRef, failureMessage(result));
                return;
            }
            if (!wasActive && isValidUserTimeout(previousTimeoutMs)) {
                saveScreenTimeout(appContext, previousTimeoutMs);
            }
            if (onChanged != null) {
                onChanged.run();
            }
        });
    }

    private static void turnOff(final Context appContext,
                                final WeakReference<ShizukuHelper.Presenter> presenterRef,
                                @Nullable final Runnable onChanged) {
        final int restore = getSavedScreenTimeout(appContext);

        Log.i(TAG, "Stay awake off: restoring " + restore
                + " (current=" + getScreenOffTimeout(appContext) + ")");

        ShizukuShell.setScreenOffTimeout(appContext, restore, result -> {
            sToggleInFlight = false;
            if (result != ShizukuShell.RESULT_OK) {
                Log.w(TAG, "Stay awake off failed, result=" + result);
                report(presenterRef, failureMessage(result));
                return;
            }
            setActive(appContext, false);
            if (onChanged != null) {
                onChanged.run();
            }
        });
    }

    static List<Intent> buildResetNetworkIntents() {
        List<Intent> intents = new ArrayList<>();
        intents.add(new Intent()
                .setClassName("com.android.settings",
                        "com.android.settings.Settings$ResetMobileNetworkSettingsActivity"));
        intents.add(new Intent(Settings.ACTION_WIRELESS_SETTINGS));
        return intents;
    }

    public static boolean openResetNetworkSettings(@NonNull Context context) {
        final Context appContext = context.getApplicationContext();
        List<Intent> intents = buildResetNetworkIntents();
        for (int i = 0; i < intents.size(); i++) {
            try {
                appContext.startActivity(new Intent(intents.get(i))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return true;
            } catch (RuntimeException ignored) {
            }
        }
        return false;
    }

    private static int getScreenOffTimeout(@NonNull Context context) {
        return Settings.System.getInt(context.getContentResolver(),
                Settings.System.SCREEN_OFF_TIMEOUT, FALLBACK_SCREEN_TIMEOUT_MS);
    }

    private static boolean isValidUserTimeout(int timeoutMs) {
        return timeoutMs >= MIN_VALID_SCREEN_TIMEOUT_MS
                && timeoutMs < STAY_AWAKE_MIN_TIMEOUT_MS;
    }

    private static int getSavedScreenTimeout(@NonNull Context context) {
        int saved = prefs(context).getInt(KEY_USER_SCREEN_TIMEOUT, FALLBACK_SCREEN_TIMEOUT_MS);
        return isValidUserTimeout(saved) ? saved : FALLBACK_SCREEN_TIMEOUT_MS;
    }

    private static void saveScreenTimeout(@NonNull Context context, int timeoutMs) {
        prefs(context).edit().putInt(KEY_USER_SCREEN_TIMEOUT, timeoutMs).commit();
    }

    private static boolean isActive(@NonNull Context context) {
        return prefs(context).getBoolean(KEY_STAY_AWAKE_ACTIVE, false);
    }

    private static void setActive(@NonNull Context context, boolean active) {
        prefs(context).edit().putBoolean(KEY_STAY_AWAKE_ACTIVE, active).commit();
    }

    private static SharedPreferences prefs(@NonNull Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    @StringRes
    private static int failureMessage(int result) {
        return result == ShizukuShell.RESULT_UNSUPPORTED
                ? R.string.shizuku_message_action_unsupported
                : R.string.shizuku_message_unavailable;
    }

    private static void report(@NonNull WeakReference<ShizukuHelper.Presenter> presenterRef,
                               @StringRes int message) {
        ShizukuHelper.Presenter presenter = presenterRef.get();
        if (presenter != null) {
            presenter.showMessage(message);
        }
    }
}
