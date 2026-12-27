/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.development;

import android.content.Context;

import com.android.settings.core.PreferenceControllerMixin;
import com.android.settingslib.development.DeveloperOptionsPreferenceController;

/**
 * Follows the developer options switch for a preference that stores its own value. The value is
 * kept when developer options are turned off.
 */
public class SelfStoredPreferenceController extends DeveloperOptionsPreferenceController
        implements PreferenceControllerMixin {

    private final String mPreferenceKey;

    public SelfStoredPreferenceController(Context context, String preferenceKey) {
        super(context);
        mPreferenceKey = preferenceKey;
    }

    @Override
    public String getPreferenceKey() {
        return mPreferenceKey;
    }
}
