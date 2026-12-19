package com.musaddiqbaluch.quickslate;

import android.content.ComponentName;
import android.content.Context;
import android.content.ServiceConnection;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;
import android.os.RemoteException;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import rikka.shizuku.Shizuku;

/**
 * Single-connection client for {@link ShizukuShellService}.
 *
 * Reuses one bound UserService at a time and unbinds cleanly when idle,
 * discarding the IBinder reference immediately per Android's cached-app
 * guidelines so orphaned :shell processes can never pile up.
 */
final class ShizukuShell {

    private static final String TAG = "ShizukuShell";
    private static final int SERVICE_VERSION = 6;
    private static final long TIMEOUT_MS = 15000L;
    private static final long IDLE_UNBIND_MS = 2000L;

    static final int RESULT_OK = 0;
    static final int RESULT_UNSUPPORTED = 1;
    static final int RESULT_UNAVAILABLE = 2;

    interface Callback {
        void onResult(int result);
    }

    interface ValueCallback {
        void onResult(int result, int value);
    }

    private static final class PendingCall {
        final int code;
        final int argument;
        final ValueCallback callback;
        final Runnable timeoutTask;
        boolean finished;

        PendingCall(int code, int argument, ValueCallback callback) {
            this.code = code;
            this.argument = argument;
            this.callback = callback;
            this.timeoutTask = () -> completeCall(this, RESULT_UNAVAILABLE, -1);
        }
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Queue<PendingCall> QUEUE = new ArrayDeque<>();

    @Nullable private static Shizuku.UserServiceArgs sArgs;
    @Nullable private static ServiceConnection sConnection;
    @Nullable private static IBinder sBinder;
    private static boolean sBinding;
    private static boolean sTransacting;

    private static final Runnable IDLE_UNBIND_TASK = ShizukuShell::unbindNow;

    private static final Shizuku.OnBinderReceivedListener BINDER_LISTENER =
            () -> MAIN.post(ShizukuShell::onShizukuBinderReceived);

    private ShizukuShell() {
    }

    static void setScreenOffTimeout(@NonNull Context context, int timeoutMs,
                                    @NonNull Callback callback) {
        enqueue(context, ShizukuShellService.CODE_SET_SCREEN_OFF_TIMEOUT, timeoutMs,
                (result, value) -> callback.onResult(result));
    }

    static void enableStayAwake(@NonNull Context context, @NonNull ValueCallback callback) {
        enqueue(context, ShizukuShellService.CODE_ENABLE_STAY_AWAKE, 0, callback);
    }

    /** Reads the current USB mode. The value is one of the UsbMode constants. */
    static void readUsbMode(@NonNull Context context, @NonNull ValueCallback callback) {
        enqueue(context, ShizukuShellService.CODE_GET_USB_MODE, 0, callback);
    }

    /** Sets a USB mode. The value is the mode that was actually observed afterwards. */
    static void setUsbMode(@NonNull Context context, int mode, @NonNull ValueCallback callback) {
        enqueue(context, ShizukuShellService.CODE_SET_USB_MODE, mode, callback);
    }

    private static void enqueue(@NonNull Context context, int code, int argument,
                                @NonNull ValueCallback callback) {
        MAIN.removeCallbacks(IDLE_UNBIND_TASK);
        if (sArgs == null) {
            Context app = context.getApplicationContext();
            sArgs = new Shizuku.UserServiceArgs(new ComponentName(
                    app.getPackageName(), ShizukuShellService.class.getName()))
                    .processNameSuffix("shell")
                    .tag(TAG)
                    .version(SERVICE_VERSION)
                    .daemon(false);
        }

        PendingCall call = new PendingCall(code, argument, callback);
        QUEUE.add(call);
        MAIN.postDelayed(call.timeoutTask, TIMEOUT_MS);
        pumpQueue();
    }

    private static void pumpQueue() {
        if (sTransacting || QUEUE.isEmpty()) {
            if (!sTransacting && QUEUE.isEmpty() && (sBinder != null || sConnection != null)) {
                MAIN.removeCallbacks(IDLE_UNBIND_TASK);
                MAIN.postDelayed(IDLE_UNBIND_TASK, IDLE_UNBIND_MS);
            }
            return;
        }

        if (sBinder != null && sBinder.isBinderAlive()) {
            runNext();
            return;
        }

        sBinder = null;
        if (sBinding) {
            return;
        }

        if (Shizuku.pingBinder()) {
            bindServiceNow();
        } else {
            try {
                Shizuku.addBinderReceivedListenerSticky(BINDER_LISTENER);
            } catch (RuntimeException e) {
                Log.w(TAG, "Could not wait for Shizuku binder", e);
                failAllPending();
            }
        }
    }

    private static void onShizukuBinderReceived() {
        try {
            Shizuku.removeBinderReceivedListener(BINDER_LISTENER);
        } catch (RuntimeException ignored) {
        }
        if (!QUEUE.isEmpty() && !sBinding && sBinder == null) {
            bindServiceNow();
        }
    }

    private static void bindServiceNow() {
        if (sArgs == null || sBinding) {
            return;
        }
        sBinding = true;
        sConnection = new ServiceConnection() {
            @Override
            public void onServiceConnected(ComponentName name, IBinder binder) {
                MAIN.post(() -> {
                    if (sConnection != this) {
                        return;
                    }
                    sBinding = false;
                    sBinder = binder;
                    pumpQueue();
                });
            }

            @Override
            public void onServiceDisconnected(ComponentName name) {
                MAIN.post(() -> {
                    if (sConnection != this) {
                        return;
                    }
                    sBinding = false;
                    sBinder = null;
                    sConnection = null;
                    if (!sTransacting) {
                        failAllPending();
                    }
                });
            }
        };

        try {
            Shizuku.bindUserService(sArgs, sConnection);
        } catch (RuntimeException e) {
            Log.w(TAG, "Could not bind Shizuku user service", e);
            sBinding = false;
            sConnection = null;
            failAllPending();
        }
    }

    private static void runNext() {
        final PendingCall call = QUEUE.peek();
        final IBinder binder = sBinder;
        if (call == null || binder == null) {
            return;
        }
        sTransacting = true;
        EXECUTOR.execute(() -> {
            int[] outcome = transact(binder, call.code, call.argument);
            MAIN.post(() -> {
                sTransacting = false;
                completeCall(call, outcome[0], outcome[1]);
                pumpQueue();
            });
        });
    }

    private static int[] transact(IBinder binder, int code, int argument) {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        int result;
        int value = -1;
        try {
            data.writeInt(argument);
            binder.transact(code, data, reply, 0);
            reply.readException();
            result = reply.readInt() == 0 ? RESULT_OK : RESULT_UNSUPPORTED;
            if (code == ShizukuShellService.CODE_ENABLE_STAY_AWAKE
                    || code == ShizukuShellService.CODE_GET_USB_MODE
                    || code == ShizukuShellService.CODE_SET_USB_MODE) {
                value = reply.readInt();
            }
        } catch (RemoteException | RuntimeException e) {
            Log.w(TAG, "Shizuku user service call failed", e);
            result = RESULT_UNAVAILABLE;
        } finally {
            data.recycle();
            reply.recycle();
        }
        return new int[] {result, value};
    }

    private static void completeCall(PendingCall call, int result, int value) {
        if (call.finished) {
            return;
        }
        call.finished = true;
        MAIN.removeCallbacks(call.timeoutTask);
        QUEUE.remove(call);
        call.callback.onResult(result, value);
    }

    private static void failAllPending() {
        while (!QUEUE.isEmpty()) {
            PendingCall call = QUEUE.peek();
            if (call != null) {
                completeCall(call, RESULT_UNAVAILABLE, -1);
            }
        }
        unbindNow();
    }

    private static void unbindNow() {
        MAIN.removeCallbacks(IDLE_UNBIND_TASK);
        try {
            Shizuku.removeBinderReceivedListener(BINDER_LISTENER);
        } catch (RuntimeException ignored) {
        }
        IBinder binder = sBinder;
        ServiceConnection conn = sConnection;
        sBinder = null;
        sConnection = null;
        sBinding = false;

        if (binder != null && binder.isBinderAlive()) {
            Parcel data = Parcel.obtain();
            try {
                binder.transact(ShizukuShellService.CODE_EXIT, data, null, IBinder.FLAG_ONEWAY);
            } catch (RemoteException | RuntimeException ignored) {
            } finally {
                data.recycle();
            }
        }
        if (sArgs != null && conn != null) {
            try {
                Shizuku.unbindUserService(sArgs, conn, true);
            } catch (RuntimeException e) {
                Log.w(TAG, "Could not unbind Shizuku user service", e);
            }
        }
    }
}
