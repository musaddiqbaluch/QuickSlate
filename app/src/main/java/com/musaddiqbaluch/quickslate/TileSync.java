package com.musaddiqbaluch.quickslate;

import android.content.ComponentName;
import android.content.Context;
import android.service.quicksettings.TileService;

import androidx.annotation.NonNull;

/**
 * One place that knows the Quick Settings tile services.
 *
 * The state of a tile is never kept as a separate flag: the card in
 * MainActivity and the tile in the shade both read the real system setting.
 * This helper asks the system to re-read a tile after the app changed
 * something, so the shade never shows a stale state.
 */
public final class TileSync {

    private TileSync() {
    }

    /** Refreshes every tile whose state may have changed. Call on the main thread. */
    public static void requestUpdate(@NonNull Context context) {
        requestUpdate(context, StayAwakeTile.class);
    }

    /**
     * Refreshes one tile service: the system starts it once, and the service
     * re-reads the real state in onStartListening().
     */
    public static void requestUpdate(@NonNull Context context,
                                     @NonNull Class<? extends TileService> service) {
        ComponentName component = new ComponentName(context, service);
        TileService.requestListeningState(context, component);
    }
}
