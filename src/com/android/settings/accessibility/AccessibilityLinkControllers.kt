/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.accessibility

import android.content.Context
import com.android.internal.view.RotationPolicy
import com.android.settings.core.BasePreferenceController
import com.android.settings.display.DeviceStateAutoRotateOverviewController
import com.android.settings.gestures.OneHandedSettingsUtils
import com.android.settings.gestures.SystemNavigationPreferenceController

// Links from the accessibility pages: the availability of the target, without its summary.

class VibrationLinkPreferenceController(context: Context, key: String) :
    VibrationPreferenceController(context, key) {
    override fun getSummary(): CharSequence? = null
}

class FlashNotificationsLinkPreferenceController(context: Context, key: String) :
    FlashNotificationsPreferenceController(context, key) {
    override fun getSummary(): CharSequence? = null
}

class NavigationModeLinkPreferenceController(context: Context, key: String) :
    BasePreferenceController(context, key) {
    override fun getAvailabilityStatus(): Int =
        if (SystemNavigationPreferenceController.isGestureAvailable(mContext)) {
            AVAILABLE
        } else {
            UNSUPPORTED_ON_DEVICE
        }
}

class OneHandedLinkPreferenceController(context: Context, key: String) :
    BasePreferenceController(context, key) {
    override fun getAvailabilityStatus(): Int =
        if (OneHandedSettingsUtils.isSupportOneHandedMode()) AVAILABLE else UNSUPPORTED_ON_DEVICE
}

/** Display shows one of its two auto-rotate rows whenever the toggle is not hidden. */
class AutoRotateLinkPreferenceController(context: Context, key: String) :
    BasePreferenceController(context, key) {
    override fun getAvailabilityStatus(): Int =
        if (RotationPolicy.isRotationLockToggleVisible(mContext)) {
            AVAILABLE
        } else {
            UNSUPPORTED_ON_DEVICE
        }
}

/** Keeps the switch here only while Display hides its own. */
class LockScreenRotationFallbackPreferenceController(context: Context, key: String) :
    LockScreenRotationPreferenceController(context, key) {
    override fun getAvailabilityStatus(): Int =
        if (RotationPolicy.isRotationLockToggleVisible(mContext)) {
            CONDITIONALLY_UNAVAILABLE
        } else {
            super.getAvailabilityStatus()
        }
}

/** The same for device state based auto-rotation. */
class DeviceStateAutoRotateFallbackController(context: Context, key: String) :
    DeviceStateAutoRotateOverviewController(context, key) {
    override fun getAvailabilityStatus(): Int =
        if (RotationPolicy.isRotationLockToggleVisible(mContext)) {
            CONDITIONALLY_UNAVAILABLE
        } else {
            super.getAvailabilityStatus()
        }
}
