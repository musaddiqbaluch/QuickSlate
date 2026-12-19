package com.musaddiqbaluch.quickslate;

import android.app.Dialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.ContextThemeWrapper;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.google.android.material.color.DynamicColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.lang.ref.WeakReference;

import rikka.shizuku.Shizuku;

/**
 * Single entry point for Shizuku in Quick Slate.
 *
 * Uses only the official Shizuku API (rikka.shizuku). It never references a
 * manager package name, so any Shizuku-compatible manager (original, Shizuku+,
 * Shevery, ...) works as long as it serves the standard Shizuku binder.
 *
 * There is no service and no polling: the state is checked on demand, when
 * the user taps a tile or the toolbar button. Call everything on the main thread.
 *
 * If the Shizuku binder has not been delivered to this process yet (a cold
 * start, for example the first tap on a Quick Settings tile after Android
 * killed the process), the check briefly waits for the binder instead of
 * immediately reporting that Shizuku is not running.
 */
public final class ShizukuHelper {

    private static final String TAG = "ShizukuHelper";
    private static final int REQUEST_CODE = 4107;

    /** How long to wait for the binder on a cold start before giving up. */
    private static final long BINDER_WAIT_MS = 2500L;

    public static final int STATUS_READY = 0;
    public static final int STATUS_NOT_RUNNING = 1;
    public static final int STATUS_UNSUPPORTED = 2;
    public static final int STATUS_PERMISSION_NEEDED = 3;
    public static final int STATUS_PERMISSION_BLOCKED = 4;
    public static final int STATUS_UNAVAILABLE = 5;

    /**
     * The surface that talks to the user: an Activity (dialog + Snackbar) or a
     * TileService (dialog + Toast). Implement it on the Activity or service
     * itself so the helper can hold it weakly and never leak it.
     */
    public interface Presenter {
        void showDialog(@NonNull Dialog dialog);

        void showMessage(@StringRes int message);
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    // State of the request that is waiting for the user's answer in Shizuku.
    @Nullable
    private static WeakReference<Presenter> sPendingPresenter;
    @Nullable
    private static Context sPendingAppContext;

    private static final Shizuku.OnRequestPermissionResultListener RESULT_LISTENER =
            (requestCode, grantResult) -> {
                if (requestCode != REQUEST_CODE) {
                    return;
                }
                // Hop to the main thread whichever thread Shizuku calls us on.
                MAIN.post(() -> finishRequest(grantResult == PackageManager.PERMISSION_GRANTED
                        ? R.string.shizuku_message_granted
                        : R.string.shizuku_message_denied));
            };

    private ShizukuHelper() {
    }

    /**
     * Runs {@code onReady} if Shizuku is running and access is granted.
     * Otherwise tells the user why, or asks for access with a dialog.
     */
    public static void ensureReady(@NonNull Context context,
                                   @NonNull Presenter presenter,
                                   @NonNull Runnable onReady) {
        ensureReady(context, presenter, onReady, true);
    }

    private static void ensureReady(@NonNull Context context,
                                    @NonNull Presenter presenter,
                                    @NonNull Runnable onReady,
                                    boolean waitForBinder) {
        Log.d(TAG, getDiagnostics());

        int status = getStatus();
        if (status == STATUS_READY) {
            onReady.run();
            return;
        }

        if (status == STATUS_NOT_RUNNING && waitForBinder) {
            // The Shizuku binder may simply not have been delivered to this
            // process yet (cold start after Android killed the process, for
            // example the first tap on a Quick Settings tile). Wait briefly
            // for it before telling the user that Shizuku is not running.
            new BinderWait(context, presenter, onReady).start();
            return;
        }

        try {
            switch (status) {
                case STATUS_PERMISSION_NEEDED:
                    presenter.showDialog(buildAccessDialog(context, presenter));
                    break;
                case STATUS_PERMISSION_BLOCKED:
                    presenter.showMessage(R.string.shizuku_message_blocked);
                    break;
                case STATUS_UNSUPPORTED:
                    presenter.showMessage(R.string.shizuku_message_unsupported);
                    break;
                case STATUS_UNAVAILABLE:
                    presenter.showMessage(R.string.shizuku_message_unavailable);
                    break;
                case STATUS_NOT_RUNNING:
                default:
                    presenter.showMessage(R.string.shizuku_message_not_running);
                    break;
            }
        } catch (RuntimeException e) {
            // Could not even show the dialog (for example a theme problem).
            Log.e(TAG, "Could not present the Shizuku state", e);
            presenter.showMessage(R.string.shizuku_message_unavailable);
        }
    }

    /** Current Shizuku state. Never throws. */
    public static int getStatus() {
        try {
            if (!Shizuku.pingBinder()) {
                return STATUS_NOT_RUNNING;
            }
            if (Shizuku.isPreV11()) {
                return STATUS_UNSUPPORTED;
            }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                return STATUS_READY;
            }
            if (Shizuku.shouldShowRequestPermissionRationale()) {
                // The user chose "Deny and don't ask again".
                return STATUS_PERMISSION_BLOCKED;
            }
            return STATUS_PERMISSION_NEEDED;
        } catch (RuntimeException e) {
            // Shizuku answered with an error, or its binder died mid-check.
            Log.w(TAG, "Shizuku check failed", e);
            return Shizuku.pingBinder() ? STATUS_UNAVAILABLE : STATUS_NOT_RUNNING;
        }
    }

    /** One-line state dump, useful to compare Shizuku forks in logcat. */
    @NonNull
    public static String getDiagnostics() {
        StringBuilder sb = new StringBuilder();
        boolean alive = Shizuku.pingBinder();
        sb.append("binderAlive=").append(alive);
        if (alive) {
            try {
                sb.append(" preV11=").append(Shizuku.isPreV11())
                        .append(" serverVersion=").append(Shizuku.getVersion())
                        .append(" serverUid=").append(Shizuku.getUid())
                        .append(" permission=").append(Shizuku.checkSelfPermission())
                        .append(" rationale=").append(Shizuku.shouldShowRequestPermissionRationale());
            } catch (RuntimeException e) {
                sb.append(" error=").append(e);
            }
        }
        return sb.toString();
    }

    @NonNull
    private static Dialog buildAccessDialog(@NonNull Context context,
                                            @NonNull Presenter presenter) {
        // A TileService context has no app theme, so apply it explicitly and
        // keep the wallpaper-based Material You colors.
        Context themed = DynamicColors.wrapContextIfAvailable(
                new ContextThemeWrapper(context, R.style.Theme_App));
        final Context appContext = context.getApplicationContext();
        final WeakReference<Presenter> presenterRef = new WeakReference<>(presenter);

        // Title, body and buttons use the Material 3 dialog typography roles
        // (Headline Small, Body Medium, Label Large). The body is a scrollable
        // layout, so it adapts to small screens, landscape and large font sizes.
        return new MaterialAlertDialogBuilder(themed)
                .setTitle(R.string.shizuku_dialog_title)
                .setView(R.layout.dialog_shizuku_permission)
                .setNegativeButton(R.string.shizuku_dialog_cancel, null)
                .setPositiveButton(R.string.shizuku_dialog_confirm,
                        (dialog, which) -> requestPermission(appContext, presenterRef))
                .create();
    }

    private static void requestPermission(@NonNull Context appContext,
                                          @NonNull WeakReference<Presenter> presenterRef) {
        sPendingAppContext = appContext;
        sPendingPresenter = presenterRef;
        try {
            // Remove first so a repeated request never registers the listener twice.
            Shizuku.removeRequestPermissionResultListener(RESULT_LISTENER);
            Shizuku.addRequestPermissionResultListener(RESULT_LISTENER);
            Shizuku.requestPermission(REQUEST_CODE);
        } catch (RuntimeException e) {
            Log.w(TAG, "Shizuku access request failed", e);
            finishRequest(R.string.shizuku_message_unavailable);
        }
    }

    private static void finishRequest(@StringRes int message) {
        try {
            Shizuku.removeRequestPermissionResultListener(RESULT_LISTENER);
        } catch (RuntimeException e) {
            Log.w(TAG, "Could not remove the Shizuku listener", e);
        }

        WeakReference<Presenter> presenterRef = sPendingPresenter;
        Context appContext = sPendingAppContext;
        sPendingPresenter = null;
        sPendingAppContext = null;

        Presenter presenter = presenterRef != null ? presenterRef.get() : null;
        if (presenter != null) {
            presenter.showMessage(message);
        } else if (appContext != null) {
            // The screen that asked is gone: fall back to a Toast.
            Toast.makeText(appContext, message, Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Waits for the Shizuku binder to reach this process, then re-runs the
     * whole ready check once. If it does not arrive within
     * {@link #BINDER_WAIT_MS}, the usual "not running" message is shown.
     */
    private static final class BinderWait {

        private final Context context;
        private final Presenter presenter;
        private final Runnable onReady;
        private final Shizuku.OnBinderReceivedListener listener;
        private final Runnable timeoutTask;
        private boolean finished;

        BinderWait(@NonNull Context context, @NonNull Presenter presenter,
                   @NonNull Runnable onReady) {
            this.context = context.getApplicationContext();
            this.presenter = presenter;
            this.onReady = onReady;
            this.listener = () -> MAIN.post(this::onReceived);
            this.timeoutTask = () -> MAIN.post(this::onTimeout);
        }

        void start() {
            try {
                // Sticky: fires at once if the binder is already present.
                Shizuku.addBinderReceivedListenerSticky(listener);
                MAIN.postDelayed(timeoutTask, BINDER_WAIT_MS);
            } catch (RuntimeException e) {
                Log.w(TAG, "Could not wait for the Shizuku binder", e);
                finish();
                presenter.showMessage(R.string.shizuku_message_not_running);
            }
        }

        private void onReceived() {
            if (finished) {
                return;
            }
            finish();
            // The binder just arrived. Run the whole check again, but do not
            // wait a second time if it is still not usable.
            ensureReady(context, presenter, onReady, false);
        }

        private void onTimeout() {
            if (finished) {
                return;
            }
            finish();
            presenter.showMessage(R.string.shizuku_message_not_running);
        }

        private void finish() {
            finished = true;
            MAIN.removeCallbacks(timeoutTask);
            try {
                Shizuku.removeBinderReceivedListener(listener);
            } catch (RuntimeException ignored) {
            }
        }
    }
}