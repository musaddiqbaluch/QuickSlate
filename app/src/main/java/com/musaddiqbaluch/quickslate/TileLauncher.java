package com.musaddiqbaluch.quickslate;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.TileService;

import androidx.annotation.NonNull;

/**
 * Opens a screen from a Quick Settings tile and closes the shade.
 *
 * From Android 14 the system accepts only the PendingIntent form of
 * startActivityAndCollapse (the Intent form throws). That form is called
 * directly and needs compileSdk 34 or higher.
 */
final class TileLauncher {

    private TileLauncher() {
    }

    /**
     * @param requestCode different codes for different targets, so Android never
     *                    reuses one PendingIntent for another
     * @return false if the system refused to launch it
     */
    static boolean launch(@NonNull TileService service, @NonNull Intent intent, int requestCode) {
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                service.startActivityAndCollapse(PendingIntent.getActivity(
                        service, requestCode, intent, PendingIntent.FLAG_IMMUTABLE));
            } else {
                service.startActivityAndCollapse(intent);
            }
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }
}
