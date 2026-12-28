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
public class ThreeFingerSwipeSettings extends DashboardFragment {

    private static final String TAG = "ThreeFingerSwipeSettings";

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        final IllustrationPreference illustration = findPreference("three_finger_swipe_video");
        if (illustration != null) {
            illustration.setContentDescription(getString(
                    R.string.accessibility_illustration_content_description,
                    getText(R.string.three_fingers_swipe_title)));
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
        return R.xml.three_finger_swipe_settings;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.three_finger_swipe_settings);
}
