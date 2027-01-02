/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.look

import android.content.Context
import android.graphics.LinearGradient
import android.graphics.Shader
import android.os.Build
import android.os.SystemProperties
import android.provider.Settings
import android.widget.TextView
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.android.settings.R
import com.android.settingslib.look.SettingsLook
import com.android.settingslib.widget.OptionalSectionDividerMixin

/**
 * The top of the page about the phone in a look: the name of the system with its version on the
 * page (HyperOS) or on a card (ColorOS), or the phone with its name and model (One UI).
 */
class AboutHeaderPreference(context: Context) :
    Preference(context), OptionalSectionDividerMixin {

    private val look = SettingsLook.of(context)

    init {
        isSelectable = false
        layoutResource =
            when (look) {
                SettingsLook.HYPER_OS -> R.layout.look_about_name
                SettingsLook.ONE_UI -> R.layout.look_about_phone
                else -> R.layout.look_about_card
            }
    }

    override fun isSectionDivider(): Boolean = look != SettingsLook.ONE_UI

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val version = context.getString(R.string.look_about_version, readVersion())
        if (look == SettingsLook.ONE_UI) {
            holder.setText(R.id.look_about_title, readPhoneName())
            holder.setText(R.id.look_about_model, Build.MODEL)
            holder.setText(R.id.look_about_version, version)
            return
        }
        holder.setText(R.id.look_about_version, version)
        if (look != SettingsLook.HYPER_OS) return
        holder.itemView.minimumHeight =
            (context.resources.configuration.screenHeightDp *
                context.resources.displayMetrics.density * PART_OF_PAGE).toInt()
        colorName(holder.findViewById(R.id.look_about_title) as TextView)
    }

    /** Gives the name two colors that go over into each other, once it has its width. */
    private fun colorName(title: TextView) {
        if (title.paint.shader != null) return
        val start = context.getColor(R.color.look_about_name_start)
        val end = context.getColor(R.color.look_about_name_end)
        title.addOnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
            if (right - left == oldRight - oldLeft) return@addOnLayoutChangeListener
            title.paint.shader =
                LinearGradient(
                    0f, 0f, (right - left).toFloat(), 0f, start, end, Shader.TileMode.CLAMP)
            title.invalidate()
        }
    }

    private fun PreferenceViewHolder.setText(id: Int, text: CharSequence) {
        (findViewById(id) as TextView).text = text
    }

    private fun readVersion(): String =
        SystemProperties.get(PROPERTY_VERSION).ifBlank { Build.VERSION.RELEASE_OR_PREVIEW_DISPLAY }

    private fun readPhoneName(): String =
        Settings.Global.getString(context.contentResolver, Settings.Global.DEVICE_NAME)
            .let { if (it.isNullOrBlank()) Build.MODEL else it }

    private companion object {
        const val PROPERTY_VERSION = "ro.synkaeon.display.version"
        const val PART_OF_PAGE = 0.44f
    }
}
