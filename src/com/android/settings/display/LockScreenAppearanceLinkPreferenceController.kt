/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.display

import android.content.Context
import com.android.settings.biometrics.face.FaceSettingsLinkPreferenceController
import com.android.settings.core.BasePreferenceController

/** The appearance link gives its place up when the other lock screen links fill the card. */
class LockScreenAppearanceLinkPreferenceController(context: Context, key: String) :
    BasePreferenceController(context, key) {

    override fun getAvailabilityStatus(): Int =
        if (AmbientDisplaySettingsController.isExternallyManaged(mContext) &&
            FaceSettingsLinkPreferenceController.isLinkable(mContext)
        ) {
            CONDITIONALLY_UNAVAILABLE
        } else {
            AVAILABLE
        }
}
