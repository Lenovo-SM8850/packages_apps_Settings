/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.inputmethod

import android.content.Context
import com.android.settings.core.BasePreferenceController

/** Corner shortcuts row of the Touchpad page, used only when there is no Mouse page. */
class TouchpadActionCornerPreferenceController(context: Context, key: String) :
    BasePreferenceController(context, key) {

    private val target = ActionCornerPreferenceController(context, key)

    override fun getAvailabilityStatus(): Int =
        if (target.isAvailable && !MouseSettingsController(mContext, preferenceKey).isAvailable) {
            AVAILABLE
        } else {
            CONDITIONALLY_UNAVAILABLE
        }
}
