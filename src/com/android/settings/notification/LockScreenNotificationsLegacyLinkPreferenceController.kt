/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.notification

import android.content.Context
import com.android.server.notification.Flags
import com.android.settings.core.BasePreferenceController

/** Link to the lock screen notification list, used while it has no page of its own. */
class LockScreenNotificationsLegacyLinkPreferenceController(context: Context, key: String) :
    BasePreferenceController(context, key) {

    override fun getAvailabilityStatus(): Int =
        if (Flags.notificationLockScreenSettings()) CONDITIONALLY_UNAVAILABLE else AVAILABLE
}
