package com.musaddiqbaluch.quickslate;

import android.content.Intent;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

import androidx.annotation.StringRes;

import java.util.List;

/**
 * Quick Settings tile: opens the system "Reset mobile network settings"
 * screen, where the user confirms the reset themselves. No Shizuku needed.
 */
public class ResetDataTile extends TileService {

    @Override
    public void onStartListening() {
        // The tile has no on/off state. It stays inactive so it is clickable.
        Tile tile = getQsTile();
        if (tile != null) {
            tile.setState(Tile.STATE_INACTIVE);
            tile.updateTile();
        }
    }

    @Override
    public void onClick() {
        List<Intent> intents = ShizukuActions.buildResetNetworkIntents();

        for (int i = 0; i < intents.size(); i++) {
            Intent intent = new Intent(intents.get(i)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if (canOpen(intent) && TileLauncher.launch(this, intent, 0)) {
                return;
            }
        }

        // A tile cannot show a Snackbar. Open the app, which shows it instead.
        showInApp(R.string.shizuku_message_device_unsupported);
    }

    /** Opens the app and asks it to show a Snackbar with this message. */
    private void showInApp(@StringRes int message) {
        Intent intent = new Intent(this, MainActivity.class)
                .putExtra(AppSnackbar.EXTRA_MESSAGE, message)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        TileLauncher.launch(this, intent, message);
    }

    /**
     * A PendingIntent launch cannot report a missing screen, so the screen is
     * checked first and the next fallback is used when it does not exist.
     * From Android 11 this check only sees the Settings app if the manifest
     * declares it in a {@code <queries>} element.
     */
    private boolean canOpen(Intent intent) {
        return intent.resolveActivity(getPackageManager()) != null;
    }
}
