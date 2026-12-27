/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.display;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;

import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;

import org.lineageos.internal.notification.LightsCapabilities;

import java.util.List;

/** Notification and battery lights, unless the device has a light page of its own. */
@SearchIndexable
public class LightsSettings extends DashboardFragment {

    private static final String TAG = "LightsSettings";

    private static final String ACTION_DEVICE_LIGHTS =
            "com.android.settings.action.DEVICE_LIGHTS_SETTINGS";

    /** False when the device has no light to set up. */
    static boolean hasContent(Context context) {
        return context.getResources().getBoolean(
                        com.android.internal.R.bool.config_intrusiveNotificationLed)
                || LightsCapabilities.supports(context, LightsCapabilities.LIGHTS_BATTERY_LED)
                || getDevicePage(context) != null;
    }

    /** The system app page that sets up every light of this device, or null. */
    static ResolveInfo getDevicePage(Context context) {
        final List<ResolveInfo> pages = context.getPackageManager().queryIntentActivities(
                new Intent(ACTION_DEVICE_LIGHTS), PackageManager.MATCH_SYSTEM_ONLY);
        return pages.isEmpty() ? null : pages.get(0);
    }

    static Intent getIntent(ResolveInfo page) {
        return new Intent(ACTION_DEVICE_LIGHTS).setComponent(
                page.activityInfo.getComponentName());
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final ResolveInfo page = getDevicePage(getContext());
        if (page != null) {
            if (savedInstanceState == null) {
                startActivity(getIntent(page));
            }
            finish();
        }
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.DISPLAY;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.lights_settings;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.lights_settings) {
                @Override
                protected boolean isPageSearchEnabled(Context context) {
                    return hasContent(context) && getDevicePage(context) == null;
                }
            };
}
