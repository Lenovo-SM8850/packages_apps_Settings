/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.gestures;

import android.app.settings.SettingsEnums;
import android.os.Bundle;

import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;
import com.android.settingslib.widget.IllustrationPreference;

@SearchIndexable
public class StatusBarBrightnessSettings extends DashboardFragment {

    private static final String TAG = "StatusBarBrightnessSettings";

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        final IllustrationPreference illustration = findPreference("status_bar_brightness_video");
        if (illustration != null) {
            illustration.setContentDescription(getString(
                    R.string.accessibility_illustration_content_description,
                    getText(R.string.status_bar_toggle_brightness_title)));
        }
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.SETTINGS_GESTURES;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.status_bar_brightness_settings;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.status_bar_brightness_settings);
}
