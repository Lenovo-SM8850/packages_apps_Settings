/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.gestures

import android.content.Context
import com.android.settings.core.BasePreferenceController

/** Link with the availability of the prevent ringing setting. */
class PreventRingingLinkPreferenceController(context: Context, key: String) :
    BasePreferenceController(context, key) {

    private val target = PreventRingingParentPreferenceController(context, key)

    override fun getAvailabilityStatus(): Int =
        if (target.isAvailable) AVAILABLE else UNSUPPORTED_ON_DEVICE
}
