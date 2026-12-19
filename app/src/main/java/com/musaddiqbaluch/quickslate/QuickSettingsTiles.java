package com.musaddiqbaluch.quickslate;

import android.app.PendingIntent;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.util.Log;
import android.widget.Toast;

import java.util.List;

public final class QuickSettingsTiles {

    private static final String TAG = "QuickSlateTiles";

    private QuickSettingsTiles() {
        // Utility container.
    }

        public abstract static class BaseTileService extends TileService {

        protected abstract int getDestination();

        protected abstract int getLabelResource();

        protected abstract int getIconResource();

        @Override
        public void onStartListening() {
            super.onStartListening();
            updateTile();
        }

        private void updateTile() {

            Tile tile = getQsTile();

            if (tile == null) {
                return;
            }

            String label = getString(getLabelResource());

            tile.setLabel(label);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.setContentDescription(label);
            }

            tile.setIcon(Icon.createWithResource(this, getIconResource()));

            // These are shortcuts, not state-changing toggles.
            tile.setState(Tile.STATE_INACTIVE);

            tile.updateTile();
        }

        @Override
        public void onClick() {
            super.onClick();

            List<Intent> intents =
                    MainActivity.createSettingsIntents(this, getDestination());

            // Unsupported on this device: do nothing.
            if (intents.isEmpty()) {
                return;
            }

            for (int i = 0; i < intents.size(); i++) {

                Intent intent = intents.get(i);

                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

                try {

                    if (Build.VERSION.SDK_INT >= 34) {

                        PendingIntent pendingIntent =
                                PendingIntent.getActivity(
                                        this,
                                        getDestination(),
                                        intent,
                                        PendingIntent.FLAG_UPDATE_CURRENT
                                                | PendingIntent.FLAG_IMMUTABLE
                                );

                        startActivityAndCollapse(pendingIntent);

                    } else {

                        startActivityAndCollapse(intent);
                    }

                    return;

                } catch (RuntimeException exception) {
                    Log.w(TAG, "Could not launch: " + intent.getAction(), exception);
                }
            }

            Toast.makeText(this, R.string.unsupported_on_device, Toast.LENGTH_SHORT).show();
        }
    }

    public static final class AccessibilityTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_ACCESSIBILITY;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_accessibility;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_accessibility;
        }
    }

    public static final class AppsTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_APPS;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_apps;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_apps;
        }
    }

    public static final class DefaultAssistantTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_DEFAULT_ASSISTANT;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_default_assistant;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_assistant;
        }
    }

    public static final class BatteryTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_BATTERY;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_battery;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_battery;
        }
    }

    public static final class DeveloperTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_DEVELOPER;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_developer;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_developer_mode;
        }
    }

    public static final class AllFilesTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_ALL_FILES;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_all_files;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_files;
        }
    }

    public static final class UnknownAppsTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_UNKNOWN_APPS;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_unknown_apps;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_install_mobile;
        }
    }

    public static final class NotificationsTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_NOTIFICATIONS;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_notifications;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_notification_settings;
        }
    }

    public static final class UsageAccessTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_USAGE_ACCESS;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_usage_access;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_query_stats;
        }
    }

    public static final class DefaultAppsTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_DEFAULT_APPS;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_default_apps;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_rocket_launch;
        }
    }

    public static final class ModifySettingsTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_MODIFY_SETTINGS;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_modify_settings;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_settings_modified;
        }
    }

    public static final class OverlayTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_OVERLAY;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_overlay;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_settings_overlay;
        }
    }

    public static final class StorageTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_STORAGE;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_storage;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_storage;
        }
    }

    public static final class VpnTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_VPN;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_vpn;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_vpn_key;
        }
    }

    public static final class PrivacySecurityTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_PRIVACY_SECURITY;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_privacy_security;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_lock;
        }
    }

    public static final class SoundVibrationTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_SOUND_VIBRATION;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_sound_vibration;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_mobile_sound;
        }
    }

    public static final class DataUsageTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_DATA_USAGE;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_data_usage;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_data_usage;
        }
    }

    public static final class AlarmsRemindersTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_ALARMS_REMINDERS;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_alarms_reminders;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_alarm_settings;
        }
    }

    public static final class KeyboardTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_KEYBOARD;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_keyboard;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_keyboard_switch;
        }
    }

    public static final class DateTimeTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_DATE_TIME;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_date_time;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_schedule;
        }
    }

    public static final class LanguageTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_LANGUAGE;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_language;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_language;
        }
    }

    public static final class OpenByDefaultTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_OPEN_BY_DEFAULT;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_open_by_default;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_open_in_new;
        }
    }

    public static final class ContactlessPaymentsTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_CONTACTLESS_PAYMENTS;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_contactless_payments;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_contactless;
        }
    }

    public static final class AccountsTile extends BaseTileService {

        @Override
        protected int getDestination() {
            return MainActivity.DEST_ACCOUNTS;
        }

        @Override
        protected int getLabelResource() {
            return R.string.qs_accounts;
        }

        @Override
        protected int getIconResource() {
            return R.drawable.ic_account_circle;
        }
    }
}