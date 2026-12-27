/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.display;

import android.content.Context;

public class LockScreenDozeBrightnessPreferenceController
        extends DozeBrightnessPreferenceController {

    public LockScreenDozeBrightnessPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        final int status = LockScreenAmbientPreferenceController.getAvailabilityStatus(mContext);
        return status == AVAILABLE ? super.getAvailabilityStatus() : status;
    }
}
