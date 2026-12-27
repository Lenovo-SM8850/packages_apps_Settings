/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.display;

import android.content.Context;
import android.hardware.display.AmbientDisplayConfiguration;

import com.android.settings.core.BasePreferenceController;

/** Hides an ambient display setting while the always-on display page, which has it too, is there. */
public class LockScreenAmbientPreferenceController extends BasePreferenceController {

    public LockScreenAmbientPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return getAvailabilityStatus(mContext);
    }

    static int getAvailabilityStatus(Context context) {
        if (!new AmbientDisplayConfiguration(context).ambientDisplayAvailable()) {
            return UNSUPPORTED_ON_DEVICE;
        }
        return new AmbientDisplayAlwaysOnPreferenceScreen(context).isAvailable(context)
                ? CONDITIONALLY_UNAVAILABLE : AVAILABLE;
    }
}
