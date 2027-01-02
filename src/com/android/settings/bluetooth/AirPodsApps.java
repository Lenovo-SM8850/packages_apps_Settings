/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.bluetooth;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Open-source apps that control AirPods. */
final class AirPodsApps {
    private static final String TAG = "AirPodsApps";

    static final class App {
        final String mName;
        final String mPackageName;
        // Null when the app is not published on Google Play.
        @Nullable final String mPlayUrl;
        final String mGithubUrl;

        private App(String name, String packageName, @Nullable String playUrl, String githubUrl) {
            mName = name;
            mPackageName = packageName;
            mPlayUrl = playUrl;
            mGithubUrl = githubUrl;
        }
    }

    /** All known apps, in alphabetical order. */
    static final List<App> ALL = List.of(
            new App("CAPod", "eu.darken.capod",
                    "https://play.google.com/store/apps/details?id=eu.darken.capod",
                    "https://github.com/d4rken-org/capod"),
            new App("LibrePods", "me.kavishdevar.librepods",
                    "https://play.google.com/store/apps/details?id=me.kavishdevar.librepods",
                    "https://github.com/librepods-org/librepods"),
            new App("PairFree", "io.github.omegadestroyer.pairfree",
                    null,
                    "https://github.com/Omega-Destroyer/PairFree"));

    private AirPodsApps() {}

    /** Returns the apps the current user can open, in alphabetical order. */
    @NonNull
    static List<App> getLaunchable(Context context) {
        final PackageManager packageManager = context.getPackageManager();
        final List<App> apps = new ArrayList<>();
        for (App app : ALL) {
            if (packageManager.getLaunchIntentForPackage(app.mPackageName) != null) {
                apps.add(app);
            }
        }
        return apps;
    }

    /** Opens the app, or returns false if it can no longer be opened. */
    static boolean launch(Context context, App app) {
        final Intent intent =
                context.getPackageManager().getLaunchIntentForPackage(app.mPackageName);
        if (intent == null) {
            return false;
        }
        try {
            context.startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            Log.w(TAG, "Cannot open " + app.mPackageName, e);
            return false;
        }
    }

    @Nullable
    static Drawable getIcon(Context context, App app) {
        try {
            return context.getPackageManager().getApplicationIcon(app.mPackageName);
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }
}
