/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.display;

import android.content.Context;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

public class SmartPixelsPreferenceController extends BasePreferenceController {

    public SmartPixelsPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return mContext.getResources().getBoolean(R.bool.config_showSmartPixels)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }
}
