/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.gestures;

import android.app.settings.SettingsEnums;
import android.os.Bundle;
import android.os.UserHandle;

import androidx.preference.ListPreference;
import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;
import com.android.settingslib.widget.IllustrationPreference;

import lineageos.providers.LineageSettings;

import org.synkaeon.settings.fragments.miscellaneous.LaunchAppAction;

@SearchIndexable
public class ThreeFingerSwipeSettings extends DashboardFragment implements
        Preference.OnPreferenceChangeListener {

    private static final String TAG = "ThreeFingerSwipeSettings";
    private static final String KEY_THREE_FINGERS_SWIPE = "three_fingers_swipe";

    private ListPreference mAction;

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        mAction = findPreference(KEY_THREE_FINGERS_SWIPE);
        mAction.setOnPreferenceChangeListener(this);

        final IllustrationPreference illustration = findPreference("three_finger_swipe_video");
        if (illustration != null) {
            illustration.setContentDescription(getString(
                    R.string.accessibility_illustration_content_description,
                    getText(R.string.three_fingers_swipe_title)));
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // The app picker changes the action too.
        mAction.setValue(Integer.toString(
                ThreeFingerSwipePreferenceController.getAction(getContext()).ordinal()));
        mAction.setSummary(ThreeFingerSwipePreferenceController.getActionSummary(getContext()));
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (LaunchAppAction.isLaunchApp(newValue)) {
            // The picker sets the action once an app is picked.
            LaunchAppAction.openPicker(getContext(),
                    LineageSettings.System.KEY_THREE_FINGERS_SWIPE_ACTION, preference.getTitle(),
                    getMetricsCategory());
            return false;
        }
        LineageSettings.System.putIntForUser(getContentResolver(),
                LineageSettings.System.KEY_THREE_FINGERS_SWIPE_ACTION,
                Integer.parseInt((String) newValue), UserHandle.USER_CURRENT);
        mAction.setSummary(ThreeFingerSwipePreferenceController.getActionSummary(getContext()));
        return true;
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
