package com.musaddiqbaluch.quickslate;

import android.app.Dialog;
import android.content.Context;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.color.DynamicColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;

/**
 * A tile cannot show a radio list, so tapping it reads the real USB mode and
 * opens a dialog with the same rows as the app screen. Choosing a mode moves
 * the radio at once and shows the wavy loading bar; "Done" stays disabled until
 * the phone has confirmed the change or refused it (the radio then slides back).
 * Android collapses the shade when a tile shows a dialog; that is expected for a
 * chooser.
 */
public class UsbModeTile extends TileService implements ShizukuHelper.Presenter {

    @Override
    public void onStartListening() {
        Tile tile = getQsTile();
        if (tile != null) {
            // A chooser has no on/off state.
            tile.setState(Tile.STATE_INACTIVE);
            tile.updateTile();
        }
    }

    @Override
    public void onClick() {
        if (isLocked()) {
            unlockAndRun(this::openChooser);
        } else {
            openChooser();
        }
    }

    private void openChooser() {
        UsbActions.readMode(this, this, new UsbActions.ModeCallback() {
            @Override
            public void onMode(int mode) {
                new Chooser(mode).show();
            }

            @Override
            public void onStopped(@StringRes int message, int observedMode) {
                if (message != 0) {
                    showMessage(message);
                }
            }
        });
    }

    @Override
    public void showMessage(@StringRes int message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    /** The dialog and its state. Radios always show the mode the phone is really in. */
    private final class Chooser implements UsbActions.ModeCallback {

        private UsbModeList list;
        private AlertDialog dialog;
        private Button done;
        private LinearProgressIndicator progress;
        private TextView status;

        // The mode the phone is really in. The radio is ahead of it only while busy.
        private int current;
        private boolean busy;

        Chooser(int currentMode) {
            this.current = currentMode;
        }

        void show() {
            // A TileService context has no app theme, so apply it explicitly and
            // keep the wallpaper-based Material You colors.
            Context themed = DynamicColors.wrapContextIfAvailable(
                    new ContextThemeWrapper(UsbModeTile.this, R.style.Theme_App));

            View content = LayoutInflater.from(themed).inflate(R.layout.dialog_usb_mode, null);
            progress = content.findViewById(R.id.usb_mode_progress);
            status = content.findViewById(R.id.usb_mode_status);
            UsbModeList.configureProgress(themed, progress);

            list = new UsbModeList(themed, content.findViewById(R.id.usb_mode_list),
                    this::onRowClicked);
            list.setSelected(current, false);

            dialog = new MaterialAlertDialogBuilder(themed)
                    .setTitle(R.string.usb_mode_title)
                    .setView(content)
                    .setPositiveButton(R.string.usb_mode_done, null)
                    .create();
            dialog.setOnShowListener(d -> {
                done = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                done.setEnabled(!busy);
            });
            showDialog(dialog);
        }

        private void onRowClicked(@NonNull View row, @NonNull UsbMode mode) {
            if (busy || mode.id == current) {
                return;
            }
            Haptics.tap(row);
            status.setVisibility(View.GONE);
            setBusy(true);
            // Move at once; it slides back if the phone does not switch.
            list.setSelected(mode.id, true);
            UsbActions.applyMode(UsbModeTile.this, UsbModeTile.this, mode.id, this);
        }

        // While busy: no Done, and the dialog cannot be dismissed by accident.
        private void setBusy(boolean busy) {
            this.busy = busy;
            if (busy) {
                progress.show();
            } else {
                progress.hide();
            }
            if (done != null) {
                done.setEnabled(!busy);
            }
            dialog.setCancelable(!busy);
            dialog.setCanceledOnTouchOutside(!busy);
        }

        @Override
        public void onMode(int mode) {
            current = mode;
            setBusy(false);
            list.setSelected(mode, true);
        }

        @Override
        public void onStopped(@StringRes int message, int observedMode) {
            if (observedMode != UsbMode.NOT_READ) {
                current = observedMode;
            }
            setBusy(false);
            // Back to what the phone is really in.
            list.setSelected(current, true);

            if (message == 0) {
                return;
            }
            if (dialog.isShowing()) {
                status.setText(message);
                status.setVisibility(View.VISIBLE);
            } else {
                showMessage(message);
            }
        }
    }
}