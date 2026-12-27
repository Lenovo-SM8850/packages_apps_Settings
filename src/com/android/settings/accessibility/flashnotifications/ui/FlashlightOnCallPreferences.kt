/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.accessibility.flashnotifications.ui

import android.content.Context
import android.provider.Settings
import androidx.preference.Preference
import com.android.internal.util.synkaeon.Utils
import com.android.settings.R
import com.android.settingslib.datastore.SettingsSystemStore
import com.android.settingslib.metadata.DiscreteStringValue
import com.android.settingslib.metadata.PersistentPreference
import com.android.settingslib.metadata.PreferenceMetadata
import com.android.settingslib.metadata.SwitchPreference
import com.android.settingslib.metadata.preferencesapi.Stability
import com.android.settingslib.preference.PreferenceBinding
import org.synkaeon.settings.preferences.SystemSettingListPreference
import org.synkaeon.settings.preferences.SystemSettingSeekBarPreference
import org.synkaeon.settings.utils.TelephonyUtils

class FlashlightOnCallPreference :
    PersistentPreference<String>, PreferenceBinding, DiscreteStringValue {
    override val key: String
        get() = KEY

    override val purpose: Int
        get() = title

    override val title: Int
        get() = R.string.flashlight_on_call_title

    override val valueType = String::class.javaObjectType

    override val supportsWrite = true

    override val values: Int
        get() = R.array.flashlight_on_call_values

    override val valuesDescription: Int
        get() = R.array.flashlight_on_call_entries

    override fun storage(context: Context) =
        SettingsSystemStore.get(context).apply { setDefaultValue(KEY, "0") }

    override fun createWidget(context: Context) = SystemSettingListPreference(context)

    override fun bind(preference: Preference, metadata: PreferenceMetadata) {
        super.bind(preference, metadata)
        preference.summary = "%s"
    }

    companion object {
        const val KEY = "flashlight_on_call"

        fun isAvailable(context: Context) =
            Utils.deviceHasFlashlight(context) && TelephonyUtils.isVoiceCapable(context)

        fun getMode(context: Context) =
            Settings.System.getInt(context.contentResolver, KEY, 0)
    }
}

class FlashlightOnCallIgnoreDndPreference :
    SwitchPreference(
        key = "flashlight_on_call_ignore_dnd",
        purpose = R.string.flashlight_on_call_ignore_dnd_summary,
        title = R.string.flashlight_on_call_ignore_dnd_title,
        summary = R.string.flashlight_on_call_ignore_dnd_summary,
    ) {
    override fun storage(context: Context) =
        SettingsSystemStore.get(context).apply { setDefaultValue(key, false) }

    override fun dependencies(context: Context) = arrayOf(FlashlightOnCallPreference.KEY)

    override fun getEnabledDescription(): String =
        "The flashlight must be set to blink when the ringer is silent."

    override fun getEnabledStability() = Stability.UNSTABLE

    override fun isEnabled(context: Context) = FlashlightOnCallPreference.getMode(context) > 1
}

class FlashlightOnCallRatePreference : PersistentPreference<Int>, PreferenceBinding {
    override val key: String
        get() = "flashlight_on_call_rate"

    override val purpose: Int
        get() = title

    override val title: Int
        get() = R.string.flashlight_on_call_rate_title

    override val valueType = Int::class.javaObjectType

    override val supportsWrite = true

    override fun storage(context: Context) =
        SettingsSystemStore.get(context).apply { setDefaultValue(key, DEFAULT_RATE) }

    override fun dependencies(context: Context) = arrayOf(FlashlightOnCallPreference.KEY)

    override fun getEnabledDescription(): String =
        "Blinking the flashlight on incoming calls must be enabled."

    override fun getEnabledStability() = Stability.UNSTABLE

    override fun isEnabled(context: Context) = FlashlightOnCallPreference.getMode(context) > 0

    override fun createWidget(context: Context) =
        SystemSettingSeekBarPreference(context).apply {
            max = 5
            min = 1
            sliderIncrement = 1
            setUnits(context.getString(R.string.unit_hz))
            setDefaultValue(DEFAULT_RATE)
        }

    companion object {
        private const val DEFAULT_RATE = 1
    }
}
