/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.inputmethod

import android.content.Context
import com.android.settings.core.BasePreferenceController

/** Touchpad page link to the corner shortcuts, while the Mouse page holds them. */
class ActionCornerLinkPreferenceController(context: Context, key: String) :
    BasePreferenceController(context, key) {

    private val target = ActionCornerPreferenceController(context, key)

    override fun getAvailabilityStatus(): Int =
        if (target.isAvailable && MouseSettingsController(mContext, preferenceKey).isAvailable) {
            AVAILABLE
        } else {
            CONDITIONALLY_UNAVAILABLE
        }
}
