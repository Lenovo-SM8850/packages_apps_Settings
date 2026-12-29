/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.display

import android.content.Context
import com.android.settings.core.BasePreferenceController

/** Link to the device's own ambient display settings, if it has them. */
class AmbientDisplaySettingsLinkPreferenceController(context: Context, key: String) :
    BasePreferenceController(context, key) {

    override fun getAvailabilityStatus(): Int =
        if (AmbientDisplaySettingsController.isExternallyManaged(mContext)) {
            AVAILABLE
        } else {
            UNSUPPORTED_ON_DEVICE
        }
}
