package com.musaddiqbaluch.quickslate;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.os.Build;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Universal Haptics Engine calibrated with realistic motor inertia thresholds
 * so that Light, Medium, and Heavy produce distinct, tactile sensations
 * on both ERM (rotating mass) and LRA (linear actuator) hardware.
 */
public final class Haptics {

    public static final int LIGHT = 0;
    public static final int MEDIUM = 1;
    public static final int HEAVY = 2;

    private static final String PREFS = "quickslate_prefs";
    private static final String KEY_ENABLED = "haptics_enabled";
    private static final String KEY_LEVEL = "haptics_level";

    // Durations tuned above motor stall thresholds:
    // - Light (35ms): Overcomes motor inertia for an instant, crisp tap.
    // - Medium (65ms): Solid tactile response for primary interactions.
    // - Heavy (115ms): Sustained stroke with unmistakable weight and feedback.
    private static final long DURATION_LIGHT = 35L;
    private static final long DURATION_MEDIUM = 65L;
    private static final long DURATION_HEAVY = 115L;

    // Amplitudes kept well above the motor stall voltage
    private static final int AMPLITUDE_LIGHT = 160;
    private static final int AMPLITUDE_MEDIUM = 210;
    private static final int AMPLITUDE_HEAVY = 255;

    // Heavy pulse pattern (for devices without amplitude control)
    private static final long[] HEAVY_PATTERN = {0L, 50L, 40L, 65L};

    private Haptics() {}

    // ------------------------------------------------------------
    // Preferences
    // ------------------------------------------------------------

    private static SharedPreferences prefs(@NonNull Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean isEnabled(@NonNull Context context) {
        return prefs(context).getBoolean(KEY_ENABLED, false);
    }

    public static void setEnabled(@NonNull Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    public static int getLevel(@NonNull Context context) {
        return normalizeLevel(prefs(context).getInt(KEY_LEVEL, MEDIUM));
    }

    public static void setLevel(@NonNull Context context, int level) {
        prefs(context).edit().putInt(KEY_LEVEL, normalizeLevel(level)).apply();
    }

    private static int normalizeLevel(int level) {
        return (level < LIGHT || level > HEAVY) ? MEDIUM : level;
    }

    // ------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------

    public static void tap(@Nullable View view) {
        if (view == null) return;

        Context context = view.getContext();
        if (isEnabled(context) && isSystemTouchFeedbackOn(context)) {
            play(view, getLevel(context));
        }
    }

    public static void preview(@Nullable View view, int level) {
        if (view == null) return;
        play(view, normalizeLevel(level));
    }

    private static boolean isSystemTouchFeedbackOn(@NonNull Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return true;
        }
        try {
            return Settings.System.getInt(
                    context.getContentResolver(),
                    Settings.System.HAPTIC_FEEDBACK_ENABLED,
                    1) != 0;
        } catch (Exception ignored) {
            return true;
        }
    }

    // ------------------------------------------------------------
    // Playback Engine
    // ------------------------------------------------------------

    private static void play(@NonNull View view, int level) {
        Vibrator vibrator = getVibrator(view.getContext());

        if (vibrator == null || !vibrator.hasVibrator()) {
            performViewFallback(view, level);
            return;
        }

        try {
            vibrator.cancel();

            // On Android 8.0+ build calibrated VibrationEffect
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                VibrationEffect effect = createCalibratedEffect(vibrator, level);
                if (effect != null) {
                    executeVibration(vibrator, effect);
                    return;
                }
            }

            // Android 7.1 and below
            executeLegacy(vibrator, level);

        } catch (Exception e) {
            performViewFallback(view, level);
        }
    }

    @Nullable
    private static VibrationEffect createCalibratedEffect(@NonNull Vibrator vibrator, int level) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null;

        boolean hasAmplitude = vibrator.hasAmplitudeControl();

        switch (level) {
            case LIGHT:
                return hasAmplitude
                        ? VibrationEffect.createOneShot(DURATION_LIGHT, AMPLITUDE_LIGHT)
                        : VibrationEffect.createOneShot(DURATION_LIGHT, VibrationEffect.DEFAULT_AMPLITUDE);

            case HEAVY:
                if (hasAmplitude) {
                    return VibrationEffect.createOneShot(DURATION_HEAVY, AMPLITUDE_HEAVY);
                } else {
                    // Double-hit stroke creates clear heavy physical contrast
                    return VibrationEffect.createWaveform(HEAVY_PATTERN, -1);
                }

            case MEDIUM:
            default:
                return hasAmplitude
                        ? VibrationEffect.createOneShot(DURATION_MEDIUM, AMPLITUDE_MEDIUM)
                        : VibrationEffect.createOneShot(DURATION_MEDIUM, VibrationEffect.DEFAULT_AMPLITUDE);
        }
    }

    @SuppressLint("MissingPermission")
    private static void executeVibration(@NonNull Vibrator vibrator, @NonNull VibrationEffect effect) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            VibrationAttributes attrs = new VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_TOUCH)
                    .build();
            vibrator.vibrate(effect, attrs);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioAttributes attrs = new AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .build();
            vibrator.vibrate(effect, attrs);
        }
    }

    @SuppressWarnings("deprecation")
    @SuppressLint("MissingPermission")
    private static void executeLegacy(@NonNull Vibrator vibrator, int level) {
        switch (level) {
            case LIGHT:
                vibrator.vibrate(DURATION_LIGHT);
                break;
            case HEAVY:
                vibrator.vibrate(HEAVY_PATTERN, -1);
                break;
            case MEDIUM:
            default:
                vibrator.vibrate(DURATION_MEDIUM);
                break;
        }
    }

    // ------------------------------------------------------------
    // View Fallback
    // ------------------------------------------------------------

    private static void performViewFallback(@NonNull View view, int level) {
        int constant;
        switch (level) {
            case LIGHT:
                constant = HapticFeedbackConstants.KEYBOARD_TAP;
                break;
            case HEAVY:
                constant = HapticFeedbackConstants.LONG_PRESS;
                break;
            case MEDIUM:
            default:
                constant = HapticFeedbackConstants.VIRTUAL_KEY;
                break;
        }

        try {
            view.performHapticFeedback(constant,
                    HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING | HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
        } catch (Exception ignored) {}
    }

    // ------------------------------------------------------------
    // System Service
    // ------------------------------------------------------------

    @Nullable
    @SuppressWarnings("deprecation")
    private static Vibrator getVibrator(@NonNull Context context) {
        Context app = context.getApplicationContext();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager manager = (VibratorManager) app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            return manager != null ? manager.getDefaultVibrator() : null;
        }
        return (Vibrator) app.getSystemService(Context.VIBRATOR_SERVICE);
    }
}