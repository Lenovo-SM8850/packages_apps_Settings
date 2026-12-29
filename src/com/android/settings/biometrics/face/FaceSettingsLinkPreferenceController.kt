/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.biometrics.face

import android.content.Context
import android.os.UserManager
import com.android.settings.core.BasePreferenceController

/** Link to Face Unlock settings, which holds "skip lock screen". */
class FaceSettingsLinkPreferenceController(context: Context, key: String) :
    BasePreferenceController(context, key) {

    override fun getAvailabilityStatus(): Int = if (isLinkable(mContext)) {
        AVAILABLE
    } else {
        UNSUPPORTED_ON_DEVICE
    }

    companion object {
        @JvmStatic
        fun isLinkable(context: Context): Boolean =
            FaceSettings.isFaceHardwareDetected(context) &&
                !context.getSystemService(UserManager::class.java)!!.isManagedProfile
    }
}
