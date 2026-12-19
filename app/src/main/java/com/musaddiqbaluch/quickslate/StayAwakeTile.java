package com.musaddiqbaluch.quickslate;

import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.widget.Toast;

import androidx.annotation.StringRes;

public class StayAwakeTile extends TileService implements ShizukuHelper.Presenter {

    private static final long REFRESH_DELAY_MS = 100L;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable refreshTask = this::refreshTile;

    private final ContentObserver timeoutObserver = new ContentObserver(mainHandler) {
        @Override
        public void onChange(boolean selfChange) {
            if (!ShizukuActions.isToggleInFlight()) {
                scheduleRefresh();
            }
        }
    };

    private boolean observing;

    @Override
    public void onStartListening() {
        startObserving();
        scheduleRefresh();
    }

    @Override
    public void onStopListening() {
        stopObserving();
        mainHandler.removeCallbacks(refreshTask);
    }

    @Override
    public void onDestroy() {
        stopObserving();
        mainHandler.removeCallbacks(refreshTask);
        super.onDestroy();
    }

    @Override
    public void onClick() {
        if (isLocked()) {
            unlockAndRun(this::toggle);
        } else {
            toggle();
        }
    }

    private void toggle() {
        if (ShizukuActions.isToggleInFlight()) {
            return;
        }
        if (ShizukuHelper.getStatus() == ShizukuHelper.STATUS_READY) {
            mainHandler.removeCallbacks(refreshTask);
            showState(!ShizukuActions.isStayAwakeEnabled(this));
        }
        ShizukuActions.toggleStayAwake(this, this, this::scheduleRefresh);
    }

    private void startObserving() {
        if (observing) {
            return;
        }
        getContentResolver().registerContentObserver(
                Settings.System.getUriFor(Settings.System.SCREEN_OFF_TIMEOUT),
                false,
                timeoutObserver);
        observing = true;
    }

    private void stopObserving() {
        if (!observing) {
            return;
        }
        getContentResolver().unregisterContentObserver(timeoutObserver);
        observing = false;
    }

    private void scheduleRefresh() {
        mainHandler.removeCallbacks(refreshTask);
        mainHandler.postDelayed(refreshTask, REFRESH_DELAY_MS);
    }

    private void refreshTile() {
        if (ShizukuActions.isToggleInFlight()) {
            return;
        }
        showState(ShizukuActions.isStayAwakeEnabled(this));
    }

    private void showState(boolean enabled) {
        Tile tile = getQsTile();
        if (tile == null) {
            return;
        }
        tile.setState(enabled ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.updateTile();
    }

    @Override
    public void showMessage(@StringRes int message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        scheduleRefresh();
    }
}
