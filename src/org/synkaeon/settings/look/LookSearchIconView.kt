/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.look

import android.content.Context
import android.util.AttributeSet
import android.widget.ImageView
import com.android.settingslib.look.SettingsLook

/** The magnifying glass of the search field, which each look has in its own weight. */
class LookSearchIconView(context: Context, attrs: AttributeSet?) : ImageView(context, attrs) {
    init {
        val icon = LookIcon.SEARCH.drawableOf(SettingsLook.of(context))
        if (icon != 0) setImageResource(icon)
    }
}
