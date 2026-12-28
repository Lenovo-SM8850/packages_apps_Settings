/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.gestures;

import android.app.settings.SettingsEnums;
import android.os.Bundle;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;

import lineageos.providers.LineageSettings;

import org.lineageos.internal.util.DeviceKeysConstants.Action;

@SearchIndexable
public class ShakeGestureSettings extends DashboardFragment {

    private static final String TAG = "ShakeGestureSettings";
    private static final String KEY_INTENSITY = "shake_gestures_intensity";

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        findPreference(LineageSettings.System.KEY_SHAKE_GESTURE_ACTION)
                .setOnPreferenceChangeListener((preference, newValue) -> {
                    updateIntensity(Integer.parseInt((String) newValue));
                    return true;
                });
    }

    @Override
    public void onResume() {
        super.onResume();
        updateIntensity(LineageSettings.System.getInt(getContentResolver(),
                LineageSettings.System.KEY_SHAKE_GESTURE_ACTION, Action.NOTHING.getValue()));
    }

    private void updateIntensity(int action) {
        final boolean hasAction = action != Action.NOTHING.getValue();
        final Preference intensity = findPreference(KEY_INTENSITY);
        intensity.setEnabled(hasAction);
        intensity.setSummary(hasAction ? R.string.shake_gestures_intensity_summary
                : R.string.shake_gestures_intensity_unavailable_summary);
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
        return R.xml.shake_gesture_settings;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.shake_gesture_settings);
}
