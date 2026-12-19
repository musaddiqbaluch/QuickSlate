package com.musaddiqbaluch.quickslate;

import android.content.Context;
import android.os.Binder;
import android.os.Parcel;
import android.os.RemoteException;
import android.provider.Settings;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Runs inside the Shizuku shell process (never inside the app process).
 *
 * Exposes fixed actions only, and force-cleans child processes so nothing
 * lingers in the background.
 */
public class ShizukuShellService extends Binder {

    // Shizuku sends 16777115 directly to raw Binder.onTransact() (16777114 is AIDL-only).
    static final int CODE_DESTROY = 16777115;
    static final int CODE_EXIT = 1;
    static final int CODE_SET_SCREEN_OFF_TIMEOUT = 2;
    static final int CODE_RESET_MOBILE_DATA = 3;
    static final int CODE_ENABLE_STAY_AWAKE = 4;
    static final int CODE_GET_USB_MODE = 5;
    static final int CODE_SET_USB_MODE = 6;

    // USB modes. Must match UsbMode in the app process.
    static final int USB_MODE_READ_FAILED = -2;
    static final int USB_MODE_UNKNOWN = -1;
    static final int USB_MODE_NONE = 0;
    static final int USB_MODE_FILE_TRANSFER = 1;
    static final int USB_MODE_PTP = 2;
    static final int USB_MODE_MIDI = 3;
    static final int USB_MODE_TETHERING = 4;

    private static final int USB_POLL_ATTEMPTS = 12;
    private static final long USB_POLL_INTERVAL_MS = 200L;

    private static final int STAY_AWAKE_TIMEOUT_MS = Integer.MAX_VALUE;
    private static final int MIN_SCREEN_OFF_TIMEOUT_MS = 1000;
    private static final long DATA_OFF_PAUSE_MS = 2000L;
    private static final long COMMAND_TIMEOUT_SECONDS = 5L;
    private static final int EXIT_FAILED = -1;

    public ShizukuShellService() {
    }

    @Keep
    public ShizukuShellService(Context context) {
    }

    @Override
    protected boolean onTransact(int code, @NonNull Parcel data, @Nullable Parcel reply,
                                 int flags) throws RemoteException {
        switch (code) {
            case CODE_DESTROY:
            case CODE_EXIT:
                System.exit(0);
                Runtime.getRuntime().halt(0);
                return true;
            case CODE_SET_SCREEN_OFF_TIMEOUT:
                return reply(reply, setScreenOffTimeout(data.readInt()));
            case CODE_RESET_MOBILE_DATA:
                return reply(reply, resetMobileData());
            case CODE_ENABLE_STAY_AWAKE:
                return replyEnableStayAwake(reply);
            case CODE_GET_USB_MODE:
                return replyUsbMode(reply, false, 0);
            case CODE_SET_USB_MODE:
                return replyUsbMode(reply, true, data.readInt());
            default:
                return super.onTransact(code, data, reply, flags);
        }
    }

    private static boolean reply(@Nullable Parcel reply, int exitCode) {
        if (reply != null) {
            reply.writeNoException();
            reply.writeInt(exitCode);
        }
        return true;
    }

    private static boolean replyEnableStayAwake(@Nullable Parcel reply) {
        int previous = readScreenOffTimeout();
        int exit = run("settings", "put", "system", Settings.System.SCREEN_OFF_TIMEOUT,
                String.valueOf(STAY_AWAKE_TIMEOUT_MS));
        if (reply != null) {
            reply.writeNoException();
            reply.writeInt(exit);
            reply.writeInt(previous);
        }
        return true;
    }

    /**
     * Reads, or sets and then verifies, the USB mode. The reply is the exit code
     * (0 = success) followed by the mode that was actually observed, so the app
     * never shows a mode the phone is not really in.
     */
    private static boolean replyUsbMode(@Nullable Parcel reply, boolean apply, int requested) {
        int exit;
        int observed;
        if (apply) {
            int setExit = setUsbFunctions(requested);
            observed = setExit == 0 ? waitForUsbMode(requested) : readUsbMode();
            exit = (setExit == 0 && observed == requested) ? 0 : EXIT_FAILED;
        } else {
            observed = readUsbMode();
            exit = observed == USB_MODE_READ_FAILED ? EXIT_FAILED : 0;
        }
        if (reply != null) {
            reply.writeNoException();
            reply.writeInt(exit);
            reply.writeInt(observed);
        }
        return true;
    }

    private static int setUsbFunctions(int mode) {
        switch (mode) {
            case USB_MODE_NONE:
                // "svc usb setFunctions" without a function selects charging only.
                return run("svc", "usb", "setFunctions");
            case USB_MODE_FILE_TRANSFER:
                return run("svc", "usb", "setFunctions", "mtp");
            case USB_MODE_PTP:
                return run("svc", "usb", "setFunctions", "ptp");
            case USB_MODE_MIDI:
                return run("svc", "usb", "setFunctions", "midi");
            case USB_MODE_TETHERING:
                return run("svc", "usb", "setFunctions", "rndis");
            default:
                return EXIT_FAILED;
        }
    }

    // A mode change re-enumerates the USB gadget, which takes a moment.
    private static int waitForUsbMode(int target) {
        int observed = USB_MODE_READ_FAILED;
        for (int i = 0; i < USB_POLL_ATTEMPTS; i++) {
            try {
                Thread.sleep(USB_POLL_INTERVAL_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
            observed = readUsbMode();
            if (observed == target) {
                return observed;
            }
        }
        return observed;
    }

    private static int readUsbMode() {
        Output out = runCapture("svc", "usb", "getFunctions");
        if (out == null || out.exit != 0) {
            return USB_MODE_READ_FAILED;
        }
        String text = out.text.toLowerCase(Locale.ROOT);
        if (text.contains("usage") || text.contains("exception")
                || text.contains("error") || text.contains("not found")) {
            return USB_MODE_READ_FAILED;
        }

        boolean mtp = false;
        boolean ptp = false;
        boolean midi = false;
        boolean tethering = false;
        boolean other = false;
        for (String token : text.split("[,\\s|]+")) {
            switch (token) {
                case "":
                case "none":
                case "adb":
                    break;
                case "mtp":
                    mtp = true;
                    break;
                case "ptp":
                    ptp = true;
                    break;
                case "midi":
                    midi = true;
                    break;
                case "rndis":
                case "ncm":
                    tethering = true;
                    break;
                default:
                    other = true;
                    break;
            }
        }

        int count = (mtp ? 1 : 0) + (ptp ? 1 : 0) + (midi ? 1 : 0) + (tethering ? 1 : 0);
        if (other || count > 1) {
            return USB_MODE_UNKNOWN;
        }
        if (mtp) {
            return USB_MODE_FILE_TRANSFER;
        }
        if (ptp) {
            return USB_MODE_PTP;
        }
        if (midi) {
            return USB_MODE_MIDI;
        }
        if (tethering) {
            return USB_MODE_TETHERING;
        }
        return USB_MODE_NONE;
    }

    private static int readScreenOffTimeout() {
        String out = runForOutput("settings", "get", "system",
                Settings.System.SCREEN_OFF_TIMEOUT);
        if (out == null) {
            return EXIT_FAILED;
        }
        try {
            return Integer.parseInt(out);
        } catch (NumberFormatException e) {
            return EXIT_FAILED;
        }
    }

    private static int setScreenOffTimeout(int timeoutMs) {
        if (timeoutMs < MIN_SCREEN_OFF_TIMEOUT_MS) {
            return EXIT_FAILED;
        }
        return run("settings", "put", "system", Settings.System.SCREEN_OFF_TIMEOUT,
                String.valueOf(timeoutMs));
    }

    private static int resetMobileData() {
        int off = run("svc", "data", "disable");
        if (off != 0) {
            return off;
        }
        try {
            Thread.sleep(DATA_OFF_PAUSE_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        int on = run("svc", "data", "enable");
        return on == 0 ? 0 : run("svc", "data", "enable");
    }

    private static int run(String... command) {
        Process process = null;
        try {
            process = new ProcessBuilder(command).redirectErrorStream(true).start();
            if (!process.waitFor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                return EXIT_FAILED;
            }
            return process.exitValue();
        } catch (IOException e) {
            return EXIT_FAILED;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return EXIT_FAILED;
        } finally {
            destroyQuietly(process);
        }
    }

    @Nullable
    private static String runForOutput(String... command) {
        Process process = null;
        try {
            process = new ProcessBuilder(command).start();
            if (!process.waitFor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                return null;
            }
            InputStream in = process.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[256];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return out.toString("UTF-8").trim();
        } catch (IOException e) {
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } finally {
            destroyQuietly(process);
        }
    }

    private static final class Output {
        final int exit;
        final String text;

        Output(int exit, String text) {
            this.exit = exit;
            this.text = text;
        }
    }

    /** Runs a command and returns its exit code with its (error-merged) output. */
    @Nullable
    private static Output runCapture(String... command) {
        Process process = null;
        try {
            process = new ProcessBuilder(command).redirectErrorStream(true).start();
            if (!process.waitFor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                return null;
            }
            InputStream in = process.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[256];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return new Output(process.exitValue(), out.toString("UTF-8").trim());
        } catch (IOException e) {
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } finally {
            destroyQuietly(process);
        }
    }

    private static void destroyQuietly(@Nullable Process process) {
        if (process == null) {
            return;
        }
        process.destroy();
        if (process.isAlive()) {
            process.destroyForcibly();
        }
    }
}