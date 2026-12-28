/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.notification;

import android.content.Context;
import android.provider.Settings;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

import org.synkaeon.settings.preferences.SoundPickerPreference;

/** Sets the sounds offered by the lock and unlock sound pickers. */
public class LockSoundPreferenceController extends BasePreferenceController {

    private static final String KEY_UNLOCK_SOUND = "unlock_sound";

    public LockSoundPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        final SoundPickerPreference preference = screen.findPreference(getPreferenceKey());
        if (preference == null) return;
        final boolean unlock = KEY_UNLOCK_SOUND.equals(getPreferenceKey());
        preference.entries = mContext.getResources().getTextArray(
                R.array.themes_lock_unlock_sounds_entries);
        preference.entryValues = mContext.getResources().getTextArray(
                unlock ? R.array.themes_unlock_sounds_values : R.array.themes_lock_sounds_values);
        preference.settingKey = getPreferenceKey();
        preference.defaultValue = unlock
                ? "/product/media/audio/ui/Unlock.ogg" : "/product/media/audio/ui/Lock.ogg";
        preference.applyConfig();
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        final boolean soundsEnabled = Settings.System.getInt(mContext.getContentResolver(),
                Settings.System.LOCKSCREEN_SOUNDS_ENABLED, 1) != 0;
        preference.setEnabled(soundsEnabled);
        if (soundsEnabled) {
            ((SoundPickerPreference) preference).applyConfig();
        } else {
            preference.setSummary(R.string.lock_sound_unavailable_summary);
        }
    }
}
