package com.musaddiqbaluch.quickslate;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.UserManager;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import java.util.ArrayList;
import java.util.List;

/**
 * A USB mode the user can choose, plus the list of modes this phone really offers.
 *
 * An option is listed only if the phone supports it, so the screen never shows
 * a choice that cannot work. Whether the phone accepts a change at all is
 * verified later by reading the mode back (see ShizukuShellService).
 */
final class UsbMode {

    /** The current mode could not be read (no Shizuku, or the phone does not report it). */
    static final int NOT_READ = ShizukuShellService.USB_MODE_READ_FAILED;
    /** The phone is in a mode that is not one of the options. */
    static final int UNKNOWN = ShizukuShellService.USB_MODE_UNKNOWN;

    static final int NONE = ShizukuShellService.USB_MODE_NONE;
    static final int FILE_TRANSFER = ShizukuShellService.USB_MODE_FILE_TRANSFER;
    static final int PTP = ShizukuShellService.USB_MODE_PTP;
    static final int MIDI = ShizukuShellService.USB_MODE_MIDI;
    static final int TETHERING = ShizukuShellService.USB_MODE_TETHERING;

    final int id;
    @StringRes
    final int label;
    @DrawableRes
    final int icon;

    private UsbMode(int id, @StringRes int label, @DrawableRes int icon) {
        this.id = id;
        this.label = label;
        this.icon = icon;
    }

    /** Options in the same order as Android's own USB settings. */
    @NonNull
    static List<UsbMode> getSupported(@NonNull Context context) {
        Context app = context.getApplicationContext();
        List<UsbMode> modes = new ArrayList<>();
        modes.add(new UsbMode(FILE_TRANSFER, R.string.usb_mode_file_transfer,
                R.drawable.ic_usb_mode_file));
        if (isTetheringAvailable(app)) {
            modes.add(new UsbMode(TETHERING, R.string.usb_mode_tethering,
                    R.drawable.ic_usb_mode_tethering));
        }
        if (app.getPackageManager().hasSystemFeature(PackageManager.FEATURE_MIDI)) {
            modes.add(new UsbMode(MIDI, R.string.usb_mode_midi,
                    R.drawable.ic_usb_mode_midi));
        }
        modes.add(new UsbMode(PTP, R.string.usb_mode_ptp, R.drawable.ic_usb_mode_ptp));
        modes.add(new UsbMode(NONE, R.string.usb_mode_none, R.drawable.ic_usb_mode_none));
        return modes;
    }

    static int indexOf(@NonNull List<UsbMode> modes, int id) {
        for (int i = 0; i < modes.size(); i++) {
            if (modes.get(i).id == id) {
                return i;
            }
        }
        return -1;
    }

    // Android has no public API to ask whether USB tethering is supported
    // (isTetheringSupported() is a system API), so the option is listed unless
    // the user or an admin has blocked tethering. Whether the phone really
    // accepts it is verified when the mode is applied: the radio only moves
    // if the phone confirms the change.
    private static boolean isTetheringAvailable(@NonNull Context context) {
        try {
            UserManager users = (UserManager) context.getSystemService(Context.USER_SERVICE);
            return users == null
                    || !users.hasUserRestriction(UserManager.DISALLOW_CONFIG_TETHERING);
        } catch (RuntimeException e) {
            return true;
        }
    }
}