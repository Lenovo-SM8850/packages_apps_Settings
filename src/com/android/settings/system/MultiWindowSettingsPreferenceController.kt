/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.system

import android.content.Context
import com.android.settings.core.BasePreferenceController

/** Entry of [MultiWindowSettings], hidden when that page would be empty. */
class MultiWindowSettingsPreferenceController(context: Context, key: String) :
    BasePreferenceController(context, key) {

    override fun getAvailabilityStatus(): Int =
        if (MultiWindowSettings.hasContent(mContext)) AVAILABLE else UNSUPPORTED_ON_DEVICE
}
