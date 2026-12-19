package com.musaddiqbaluch.quickslate;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Resources;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.MainThread;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.google.android.material.snackbar.Snackbar;

/**
 * The one place that shows a Snackbar in Quick Slate. Every Activity uses it and
 * only passes the message, so the look and position are the same everywhere.
 *
 * <pre>
 *   AppSnackbar.show(activity, R.string.some_message);
 *   AppSnackbar.show(activity, R.string.some_message, Snackbar.LENGTH_SHORT);
 * </pre>
 *
 * The Snackbar is placed on the root layout of the screen. If the screen has a
 * view with the id {@code snackbar_anchor} (the home screen has one, sitting
 * just above the navigation bar), the Snackbar is anchored to it.
 *
 * A Quick Settings tile is a Service with no window, so it cannot show a
 * Snackbar. Tiles keep using a Toast.
 */
public final class AppSnackbar {

    /**
     * Intent extra: the string resource id of a message to show when a screen is
     * opened. Used by Quick Settings tiles, which cannot show a Snackbar themselves.
     */
    public static final String EXTRA_MESSAGE = "com.musaddiqbaluch.quickslate.extra.SNACKBAR_MESSAGE";

    private AppSnackbar() {
    }

    /**
     * Shows the message that a Quick Settings tile put in the intent, once. The
     * extra is removed afterwards, so a rotation does not show it again.
     */
    @MainThread
    public static void showFromIntent(@Nullable final Activity activity, @Nullable Intent intent) {
        if (activity == null || intent == null || !intent.hasExtra(EXTRA_MESSAGE)) {
            return;
        }

        final int message = intent.getIntExtra(EXTRA_MESSAGE, 0);
        intent.removeExtra(EXTRA_MESSAGE);

        // The extra can come from outside the app (the screen is exported), so
        // an id that is not one of our strings is ignored.
        try {
            activity.getResources().getString(message);
        } catch (Resources.NotFoundException e) {
            return;
        }

        // After the first layout, so the Snackbar finds its anchor.
        activity.getWindow().getDecorView().post(new Runnable() {
            @Override
            public void run() {
                show(activity, message);
            }
        });
    }

    /** Long message (the default), for results the user should have time to read. */
    @MainThread
    public static void show(@Nullable Activity activity, @StringRes int message) {
        show(activity, message, Snackbar.LENGTH_LONG);
    }

    /**
     * @param duration {@link Snackbar#LENGTH_SHORT}, {@link Snackbar#LENGTH_LONG}
     *                 or {@link Snackbar#LENGTH_INDEFINITE}
     */
    @MainThread
    public static void show(@Nullable Activity activity, @StringRes int message, int duration) {
        // The screen may be gone when a slow action finishes (for example a
        // Shizuku command): dropping the message is better than crashing.
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }

        View root = findRoot(activity);
        if (root == null) {
            return;
        }

        Snackbar snackbar = Snackbar.make(root, message, duration);

        View anchor = activity.findViewById(R.id.snackbar_anchor);
        if (anchor != null) {
            snackbar.setAnchorView(anchor);
        }

        snackbar.show();
    }

    /** The root layout of the screen's content (for example the CoordinatorLayout). */
    @Nullable
    private static View findRoot(Activity activity) {
        View content = activity.findViewById(android.R.id.content);
        if (content instanceof ViewGroup && ((ViewGroup) content).getChildCount() > 0) {
            return ((ViewGroup) content).getChildAt(0);
        }
        return content;
    }
}
