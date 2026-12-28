/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.gestures;

import android.content.Context;

import androidx.preference.Preference;

import com.android.settings.core.BasePreferenceController;

import org.synkaeon.settings.preferences.KeyActionListPreference;

/** Updates a gesture action when its page resumes, such as after an app was picked. */
public class KeyActionPreferenceController extends BasePreferenceController {

    public KeyActionPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void updateState(Preference preference) {
        ((KeyActionListPreference) preference).refresh();
    }
}
