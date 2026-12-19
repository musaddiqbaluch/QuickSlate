package com.musaddiqbaluch.quickslate;

import android.app.Dialog;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import java.lang.ref.WeakReference;

/**
 * Reads and changes the USB mode through Shizuku. One request at a time,
 * main thread only. Nothing runs in the background: every call starts from a tap
 * or from opening the USB mode screen.
 */
final class UsbActions {

    interface ModeCallback {
        /** The mode that is really active now (a UsbMode constant). */
        void onMode(int mode);

        /**
         * The request did not finish. {@code message} is a string to show, or 0 if the
         * user was already shown a dialog. {@code observedMode} is the mode the phone
         * was seen in, or UsbMode.NOT_READ if it is not known.
         */
        void onStopped(@StringRes int message, int observedMode);
    }

    private static boolean sBusy;

    private UsbActions() {
    }

    static void readMode(@NonNull Context context,
                         @NonNull ShizukuHelper.Presenter presenter,
                         @NonNull ModeCallback callback) {
        if (sBusy) {
            callback.onStopped(0, UsbMode.NOT_READ);
            return;
        }
        sBusy = true;
        final Context appContext = context.getApplicationContext();

        ShizukuHelper.ensureReady(context, guard(presenter, callback), () ->
                ShizukuShell.readUsbMode(appContext, (result, value) -> {
                    sBusy = false;
                    if (result == ShizukuShell.RESULT_OK) {
                        callback.onMode(value);
                    } else {
                        callback.onStopped(result == ShizukuShell.RESULT_UNSUPPORTED
                                ? R.string.usb_mode_device_unsupported
                                : R.string.shizuku_message_unavailable, UsbMode.NOT_READ);
                    }
                }));
    }

    static void applyMode(@NonNull Context context,
                          @NonNull ShizukuHelper.Presenter presenter,
                          int mode,
                          @NonNull ModeCallback callback) {
        if (sBusy) {
            callback.onStopped(0, UsbMode.NOT_READ);
            return;
        }
        sBusy = true;
        final Context appContext = context.getApplicationContext();

        ShizukuHelper.ensureReady(context, guard(presenter, callback), () ->
                ShizukuShell.setUsbMode(appContext, mode, (result, value) -> {
                    sBusy = false;
                    if (result == ShizukuShell.RESULT_OK) {
                        callback.onMode(value);
                    } else if (result == ShizukuShell.RESULT_UNSUPPORTED) {
                        // The phone did not end up in the requested mode.
                        callback.onStopped(R.string.usb_mode_apply_failed, value);
                    } else {
                        callback.onStopped(R.string.shizuku_message_unavailable,
                                UsbMode.NOT_READ);
                    }
                }));
    }

    // Shizuku not ready (or asking for access): the request ends here, and the
    // caller is told so its screen can leave the loading state.
    private static ShizukuHelper.Presenter guard(@NonNull ShizukuHelper.Presenter presenter,
                                                 @NonNull ModeCallback callback) {
        final WeakReference<ShizukuHelper.Presenter> ref = new WeakReference<>(presenter);
        return new ShizukuHelper.Presenter() {
            @Override
            public void showDialog(@NonNull Dialog dialog) {
                sBusy = false;
                ShizukuHelper.Presenter p = ref.get();
                if (p != null) {
                    p.showDialog(dialog);
                }
                callback.onStopped(0, UsbMode.NOT_READ);
            }

            @Override
            public void showMessage(@StringRes int message) {
                sBusy = false;
                callback.onStopped(message, UsbMode.NOT_READ);
            }
        };
    }
}
