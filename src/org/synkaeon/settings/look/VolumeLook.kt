/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.look

import android.content.Context
import androidx.annotation.LayoutRes
import com.android.settings.R
import com.android.settingslib.look.SettingsLook

/** Where a volume slider has its icon. */
object VolumeLook {

    /** The layout of the slider rows in the look of [context]. All have the same views. */
    @JvmStatic
    @LayoutRes
    fun layoutFor(context: Context): Int =
        when (SettingsLook.of(context)) {
            SettingsLook.HYPER_OS -> R.layout.look_volume_slider_icon_above
            SettingsLook.ONE_UI, SettingsLook.COLOR_OS -> R.layout.look_volume_slider_icon_beside
            else -> R.layout.preference_volume_slider
        }
}
