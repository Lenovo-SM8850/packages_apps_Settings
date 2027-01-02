/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.look

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import com.android.settings.R
import com.android.settingslib.look.R as LookR
import com.android.settingslib.look.SettingsLook
import com.android.settingslib.widget.theme.R as ThemeR

/** The network that the phone is connected to, which is a card in the blue of HyperOS. */
object LookWifiCard {

    /** Draws [row] in blue while [isConnected], and as all others before and after that. */
    @JvmStatic
    fun bind(row: View, isConnected: Boolean) {
        val context = row.context
        if (SettingsLook.of(context) != SettingsLook.HYPER_OS) return
        // The list puts this behind the row after it is bound, see SettingsLookRows.
        row.setTag(
            ThemeR.id.settingslib_look_background,
            if (isConnected) context.getDrawable(R.drawable.look_wifi_connected) else null)
        val onBlue =
            SettingsLook.colorOf(context, LookR.attr.settingsLookOnAccentColor, Color.WHITE)
        paint(row, if (isConnected) ColorStateList.valueOf(onBlue) else null)
    }

    /** Gives all in [view] the [color], or its own one again without a color. */
    private fun paint(view: View, color: ColorStateList?) {
        when (view) {
            is TextView -> {
                val own = view.ownColor { view.textColors }
                (color ?: own)?.let { view.setTextColor(it) }
            }
            is ImageView -> {
                val own = view.ownColor { view.imageTintList }
                view.imageTintList = color ?: own
            }
            is ViewGroup -> for (i in 0 until view.childCount) paint(view.getChildAt(i), color)
        }
    }

    /** The color that the view had at first. The row is used again for other networks. */
    private fun View.ownColor(read: () -> ColorStateList?): ColorStateList? {
        if (getTag(R.id.look_own_color_saved) != true) {
            setTag(R.id.look_own_color_saved, true)
            setTag(R.id.look_own_color, read())
        }
        return getTag(R.id.look_own_color) as ColorStateList?
    }
}
