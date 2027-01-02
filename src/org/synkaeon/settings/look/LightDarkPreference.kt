/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.look

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.RadioButton
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.view.updatePadding
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.android.settings.R
import com.android.settings.display.darkmode.DarkThemeBatterySaver
import com.android.settingslib.look.R as LookR
import com.android.settingslib.look.SettingsLook
import com.android.settingslib.widget.OptionalSectionDividerMixin

/**
 * The light and the dark theme as two pictures, which the looks have at the top of the display
 * page. In HyperOS they are on the page itself, in the others in a card with a button each.
 */
class LightDarkPreference(context: Context) :
    Preference(context), OptionalSectionDividerMixin {

    private val look = SettingsLook.of(context)

    init {
        layoutResource = R.layout.look_light_dark
        isSelectable = false
    }

    override fun isSectionDivider(): Boolean = look == SettingsLook.HYPER_OS

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        // Without a card the pictures are further away from the title than other parts.
        if (look == SettingsLook.HYPER_OS) {
            holder.itemView.updatePadding(
                top = (PAGE_PADDING_DP * context.resources.displayMetrics.density).toInt())
        }
        val isDark =
            context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES
        // Battery Saver can hold the dark theme, as the row for it says.
        val canChange = !DarkThemeBatterySaver.isLocked(context)
        bindOption(
            holder.itemView.requireViewById(R.id.light), R.string.look_light_mode, isDark = false,
            isChosen = !isDark, canChange)
        bindOption(
            holder.itemView.requireViewById(R.id.dark), R.string.look_dark_mode, isDark = true,
            isChosen = isDark, canChange)
    }

    private fun bindOption(
        option: View,
        @StringRes name: Int,
        isDark: Boolean,
        isChosen: Boolean,
        canChange: Boolean,
    ) {
        val hasFrame = look == SettingsLook.HYPER_OS
        option.requireViewById<LightDarkPictureView>(R.id.picture).apply {
            isSquare = hasFrame
            // In a card the picture needs some space above it.
            (layoutParams as ViewGroup.MarginLayoutParams).topMargin =
                if (hasFrame) 0 else (CARD_PADDING_DP * resources.displayMetrics.density).toInt()
            isDarkPicture = isDark
            hasFrameAround = hasFrame && isChosen
        }
        option.requireViewById<TextView>(R.id.label).apply {
            setText(name)
            val color =
                if (hasFrame && isChosen) LookR.attr.settingsLookAccentColor
                else android.R.attr.textColorPrimary
            setTextColor(SettingsLook.colorOf(context, color, currentTextColor))
        }
        option.requireViewById<RadioButton>(R.id.button).apply {
            visibility = if (hasFrame) View.GONE else View.VISIBLE
            isChecked = isChosen
        }
        option.isEnabled = canChange
        option.alpha = if (canChange) 1f else DISABLED_ALPHA
        option.setOnClickListener {
            if (!isChosen) {
                context.getSystemService(UiModeManager::class.java)
                    ?.setNightModeActivated(isDark)
            }
        }
        option.accessibilityDelegate =
            object : View.AccessibilityDelegate() {
                override fun onInitializeAccessibilityNodeInfo(
                    host: View, info: AccessibilityNodeInfo,
                ) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    info.className = RadioButton::class.java.name
                    info.isCheckable = true
                    info.isChecked = isChosen
                }
            }
    }

    private companion object {
        const val DISABLED_ALPHA = 0.4f
        const val CARD_PADDING_DP = 24
        const val PAGE_PADDING_DP = 8
    }
}
