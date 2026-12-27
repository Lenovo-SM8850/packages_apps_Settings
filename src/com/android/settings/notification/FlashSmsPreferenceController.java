/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.notification;

import android.content.Context;

import com.android.settings.core.BasePreferenceController;

import org.synkaeon.settings.utils.TelephonyUtils;

/** Shows the flash SMS switch on devices that receive SMS. */
public class FlashSmsPreferenceController extends BasePreferenceController {

    public FlashSmsPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return TelephonyUtils.isSmsCapable(mContext) ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }
}
