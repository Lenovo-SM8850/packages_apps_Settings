/*
 * Copyright (C) 2025 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.android.settings.display

import android.app.settings.SettingsEnums
import android.app.settings.SettingsEnums.ACTION_AMBIENT_DISPLAY_ALWAYS_ON
import android.content.Context
import android.hardware.display.AmbientDisplayConfiguration
import android.os.Bundle
import android.os.SystemProperties
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import android.provider.Settings.Secure.DOZE_ALWAYS_ON
import androidx.fragment.app.Fragment
import androidx.preference.Preference
import com.android.internal.R.bool.config_dozeSupportsAodInactivityDetection
import com.android.internal.R.bool.config_dozeSupportsAodWallpaper
import com.android.settings.CatalystFragment
import com.android.settings.CatalystSettingsActivity
import com.android.settings.R
import com.android.settings.contract.KEY_AMBIENT_DISPLAY_ALWAYS_ON
import com.android.settings.core.PreferenceScreenMixin
import com.android.settings.display.AmbientDisplayAlwaysOnPreferenceScreenController.isAodSuppressedByBedtime
import com.android.settings.display.AmbientDisplaySettingsController
import com.android.settings.display.ambient.AmbientDisplayIllustration
import com.android.settings.display.ambient.AmbientDisplayMainSwitchPreference
import com.android.settings.display.ambient.AmbientDisplayStorage
import com.android.settings.display.ambient.AmbientDisplayTopIntroPreference
import com.android.settings.display.ambient.AmbientInactivityDetectionPreference
import com.android.settings.display.ambient.AmbientWallpaperPreference
import com.android.settings.metrics.PreferenceActionMetricsProvider
import com.android.settings.restriction.PreferenceRestrictionMixin
import com.android.settings.utils.makeLaunchIntent
import com.android.settingslib.PrimarySwitchPreferenceBinding
import com.android.settingslib.datastore.HandlerExecutor
import com.android.settingslib.datastore.KeyValueStore
import com.android.settingslib.datastore.KeyedObserver
import com.android.settingslib.datastore.SettingsSecureStore
import com.android.settingslib.datastore.SettingsSystemStore
import com.android.settingslib.metadata.BooleanValuePreference
import com.android.settingslib.metadata.PreferenceAvailabilityProvider
import com.android.settingslib.metadata.PreferenceCategory as Category
import com.android.settingslib.metadata.PreferenceLifecycleContext
import com.android.settingslib.metadata.PreferenceLifecycleProvider
import com.android.settingslib.metadata.PreferenceMetadata
import com.android.settingslib.metadata.PreferenceSummaryProvider
import com.android.settingslib.metadata.ProvidePreferenceScreen
import com.android.settingslib.metadata.ReadWritePermit
import com.android.settingslib.metadata.SensitivityLevel
import com.android.settingslib.metadata.SwitchPreference
import com.android.settingslib.metadata.preferenceHierarchy
import com.android.settingslib.metadata.preferencesapi.PreferencesApiScreen.Companion.APP_FUNCTION_UNCATEGORIZED
import com.android.settingslib.metadata.preferencesapi.Stability
import com.android.settingslib.preference.PreferenceBinding
import com.android.systemui.shared.Flags.aodInactivityDetection
import kotlinx.coroutines.CoroutineScope
import org.synkaeon.settings.fragments.lockscreen.AodImageSettings
import org.synkaeon.settings.preferences.SystemSettingSeekBarPreference
import org.synkaeon.settings.utils.RelatedLinks

// LINT.IfChange
/**
 * Contains the PrimarySwitchPreference for use on the Display setting page, and also the preference
 * subpage for additional related settings.
 */
@ProvidePreferenceScreen(AmbientDisplayAlwaysOnPreferenceScreen.KEY)
open class AmbientDisplayAlwaysOnPreferenceScreen(context: Context) :
    PreferenceScreenMixin,
    BooleanValuePreference,
    PrimarySwitchPreferenceBinding,
    PreferenceActionMetricsProvider,
    PreferenceAvailabilityProvider,
    PreferenceRestrictionMixin,
    PreferenceLifecycleProvider,
    PreferenceSummaryProvider {
    override fun tags(context: Context) =
        arrayOf(APP_FUNCTION_UNCATEGORIZED, KEY_AMBIENT_DISPLAY_ALWAYS_ON)

    private val ambientWallpaperPreference = AmbientWallpaperPreference(context)
    private lateinit var keyedObserver: KeyedObserver<String>

    override val title: Int
        get() = R.string.doze_always_on_title2

    override val key: String
        get() = KEY

    // TODO(b/462618020) Catalyst-purpose: replace default purpose with 2 line description
    override val purpose: Int
        get() = R.string.ambient_display_always_on_screen_purpose

    override val keywords: Int
        get() = R.string.keywords_always_show_time_info

    override val indexable
        get() = true

    override fun getMetricsCategory() = SettingsEnums.AMBIENT_DISPLAY_ALWAYS_ON

    override val highlightMenuKey: Int
        get() = R.string.menu_key_display

    override val preferenceActionMetrics: Int
        get() = ACTION_AMBIENT_DISPLAY_ALWAYS_ON

    override val restrictionKeys: Array<String>
        get() = arrayOf(UserManager.DISALLOW_AMBIENT_DISPLAY)

    override fun getEnabledDescription(): String =
        "This setting must not be restricted by a device administrator."

    override fun getEnabledStability() = Stability.UNSTABLE

    override fun isEnabled(context: Context) = super<PreferenceRestrictionMixin>.isEnabled(context)

    override val availabilityDescription =
        "The device must support ambient display always on, and the user must not have display inversion enabled."

    override fun getAvailabilityStability() = Stability.UNSTABLE

    override fun isAvailable(context: Context): Boolean {
        if (AmbientDisplaySettingsController.isExternallyManaged(context)) return false
        return !SystemProperties.getBoolean(PROP_AWARE_AVAILABLE, false) &&
            AmbientDisplayConfiguration(context).alwaysOnAvailableForUser(UserHandle.myUserId())
    }

    override fun getSummary(context: Context): CharSequence? =
        context.getText(
            if (isAodSuppressedByBedtime(context)) {
                R.string.aware_summary_when_bedtime_on
            } else if (context.isAmbientWallpaperOptionsAvailable) {
                if (ambientWallpaperPreference.isChecked()) {
                    R.string.doze_always_on_summary_with_wallpaper
                } else {
                    R.string.doze_always_on_summary_without_wallpaper
                }
            } else {
                R.string.doze_always_on_summary_short
            }
        )

    override fun onCreate(context: PreferenceLifecycleContext) {
        if (isEntryPoint(context)) {
            keyedObserver = KeyedObserver { _, _ -> context.notifyPreferenceChange(KEY) }
            ambientWallpaperPreference
                .storage(context)
                .addObserver(AmbientWallpaperPreference.KEY, keyedObserver, HandlerExecutor.main)
        }
    }

    override fun onDestroy(context: PreferenceLifecycleContext) {
        if (isEntryPoint(context)) {
            ambientWallpaperPreference
                .storage(context)
                .removeObserver(AmbientWallpaperPreference.KEY, keyedObserver)
        }
    }

    override fun fragmentClass(): Class<out Fragment>? = AmbientPreferenceFragment::class.java

    override fun hasCompleteHierarchy() = true

    override fun getLaunchIntent(context: Context, metadata: PreferenceMetadata?) =
        makeLaunchIntent(context, AmbientDisplayAlwaysOnActivity::class.java, metadata?.key)

    override fun getPreferenceHierarchy(context: Context, coroutineScope: CoroutineScope) =
        preferenceHierarchy(context) {
            +AmbientDisplayTopIntroPreference()
            +AmbientDisplayIllustration(context)
            +AmbientDisplayMainSwitchPreference()
            +AmbientDisplaySchedulePreference(context)
            +AmbientDisplayChargingPreference()
            +AmbientDisplayBrightnessPreference(context)
            +AmbientDisplayBrightnessPreference(context, "pulse_brightness")
            +AmbientDisplayForceBrightnessPreference()
            if (context.isAmbientInactivityDetectionAvailable) {
                +AmbientInactivityDetectionPreference(context)
            }
            +AmbientDisplayImagePreference()
            if (context.isAmbientWallpaperOptionsAvailable) {
                +Category(
                    "ambient_wallpaperGroup",
                    R.string.ambient_wallpaper_group_purpose,
                    R.string.doze_always_on_wallpaper_options,
                ) +=
                    {
                        +ambientWallpaperPreference
                    }
            }
        }

    override fun storage(context: Context): KeyValueStore = AmbientDisplayStorage(context)

    override fun getReadPermissions(context: Context) = SettingsSecureStore.getReadPermissions()

    override fun getWritePermissions(context: Context) = SettingsSecureStore.getWritePermissions()

    override fun getReadPermit(context: Context, callingPid: Int, callingUid: Int) =
        ReadWritePermit.ALLOW

    override fun getWritePermit(context: Context, callingPid: Int, callingUid: Int) =
        ReadWritePermit.ALLOW

    override val supportsWrite = true
    override val sensitivityLevel
        get() = SensitivityLevel.NO_SENSITIVITY

    companion object {
        const val KEY = "ambient_display_always_on_screen"
        const val PROP_AWARE_AVAILABLE = "ro.vendor.aware_available"

        private val Context.isAmbientWallpaperOptionsAvailable: Boolean
            get() = resources.getBoolean(config_dozeSupportsAodWallpaper)

        private val Context.isAmbientInactivityDetectionAvailable: Boolean
            get() =
                aodInactivityDetection() &&
                    resources.getBoolean(config_dozeSupportsAodInactivityDetection)
    }
}

// LINT.ThenChange(AmbientDisplayAlwaysOnPreferenceScreenController.java)

class AmbientDisplayAlwaysOnActivity :
    CatalystSettingsActivity(
        AmbientDisplayAlwaysOnPreferenceScreen.KEY,
        AmbientPreferenceFragment::class.java,
    )

class AmbientPreferenceFragment : CatalystFragment() {
    override fun getPreferenceScreenBindingKey(context: Context): String {
        return AmbientDisplayAlwaysOnPreferenceScreen.KEY
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        super.onCreatePreferences(savedInstanceState, rootKey)
        // The page is built from its metadata; the links come on top of it.
        addPreferencesFromResource(R.xml.always_on_display_related)
        RelatedLinks.update(this)
    }
}

/** Whether the always-on display is on, or can come on by itself while charging or on schedule. */
private fun Context.isAlwaysOnUsed() =
    AmbientDisplayStorage(this).getBoolean(DOZE_ALWAYS_ON) == true ||
        Settings.Secure.getInt(contentResolver, Settings.Secure.DOZE_ON_CHARGE, 0) != 0 ||
        Settings.Secure.getInt(contentResolver, Settings.Secure.DOZE_ALWAYS_ON_AUTO_MODE, 0) != 0

class AmbientDisplaySchedulePreference(context: Context) :
    PreferenceMetadata, PreferenceBinding, PreferenceSummaryProvider, PreferenceLifecycleProvider {
    private val controller = AODSchedulePreferenceController(context, key)

    override val key: String
        get() = "always_on_display_schedule"

    override val purpose: Int
        get() = title

    override val title: Int
        get() = R.string.always_on_display_schedule_title

    override fun getSummary(context: Context): CharSequence = controller.getSummary()

    override fun bind(preference: Preference, metadata: PreferenceMetadata) {
        super.bind(preference, metadata)
        preference.fragment = AODSchedule::class.java.name
    }

    override fun onResume(context: PreferenceLifecycleContext) {
        context.notifyPreferenceChange(key)
    }
}

class AmbientDisplayImagePreference :
    PreferenceMetadata, PreferenceBinding, PreferenceSummaryProvider, PreferenceLifecycleProvider {

    override val key: String
        get() = "aod_image_settings"

    override val purpose: Int
        get() = R.string.lockscreen_custom_image_summary

    override val title: Int
        get() = R.string.lockscreen_custom_image_enabled_title

    override fun getEnabledDescription(): String = "A custom clock style must be selected."

    override fun getEnabledStability() = Stability.UNSTABLE

    override fun isEnabled(context: Context) =
        Settings.Secure.getInt(
            context.contentResolver,
            Settings.Secure.LOCK_SCREEN_CUSTOM_CLOCK_STYLE,
            0,
        ) != 0

    override fun getSummary(context: Context): CharSequence =
        context.getText(
            if (isEnabled(context)) R.string.lockscreen_custom_image_summary
            else R.string.lockscreen_custom_clock_required_summary
        )

    override fun bind(preference: Preference, metadata: PreferenceMetadata) {
        super.bind(preference, metadata)
        preference.fragment = AodImageSettings::class.java.name
    }

    override fun onResume(context: PreferenceLifecycleContext) {
        context.notifyPreferenceChange(key)
    }
}

class AmbientDisplayChargingPreference :
    SwitchPreference(
        key = "doze_on_charge",
        purpose = R.string.doze_on_charge_summary,
        title = R.string.doze_on_charge_title,
        summary = R.string.doze_on_charge_summary,
    ) {
    override fun storage(context: Context) =
        SettingsSecureStore.get(context).apply { setDefaultValue(key, false) }
}

class AmbientDisplayForceBrightnessPreference :
    SwitchPreference(
        key = "doze_brightness_force",
        purpose = R.string.doze_brightness_force_summary,
        title = R.string.doze_brightness_force_title,
    ),
    PreferenceSummaryProvider,
    PreferenceLifecycleProvider {
    override fun storage(context: Context) =
        SettingsSystemStore.get(context).apply { setDefaultValue(key, false) }

    override fun getEnabledDescription(): String = "Adaptive brightness must be turned off."

    override fun getEnabledStability() = Stability.UNSTABLE

    // Only a manual screen brightness limits the custom values.
    override fun isEnabled(context: Context) =
        Settings.System.getInt(
            context.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
        ) != Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC

    override fun getSummary(context: Context): CharSequence =
        context.getText(
            if (isEnabled(context)) R.string.doze_brightness_force_summary
            else R.string.doze_brightness_force_unavailable_summary
        )

    override fun onResume(context: PreferenceLifecycleContext) {
        context.notifyPreferenceChange(key)
    }
}

class AmbientDisplayBrightnessPreference(
    context: Context,
    override val key: String = "doze_brightness",
) :
    PreferenceMetadata, PreferenceBinding, PreferenceAvailabilityProvider, PreferenceLifecycleProvider {
    private val controller = DozeBrightnessPreferenceController(context, key)

    override val purpose: Int
        get() = title

    override val title: Int
        get() = if (key == "pulse_brightness") R.string.ambient_pulse_brightness_title
            else R.string.ambient_doze_brightness_title

    override val availabilityDescription =
        "The device must support always-on display and the corresponding brightness control."

    override fun getAvailabilityStability() = Stability.UNSTABLE

    override fun isAvailable(context: Context) = controller.isAvailable

    // The pulse brightness applies to ambient display wake-ups, not only to always-on.
    override fun dependencies(context: Context) =
        if (key == "pulse_brightness") arrayOf()
        else arrayOf(AmbientDisplayMainSwitchPreference.KEY, Settings.Secure.DOZE_ON_CHARGE)

    override fun getEnabledDescription(): String? =
        if (key == "pulse_brightness") null
        else "Always-on display must be turned on, scheduled or set to show when charging."

    override fun getEnabledStability() = Stability.UNSTABLE

    override fun isEnabled(context: Context) = key == "pulse_brightness" || context.isAlwaysOnUsed()

    override fun createWidget(context: Context) =
        SystemSettingSeekBarPreference(context).apply {
            min = -1
            max = 255
        }

    override fun bind(preference: Preference, metadata: PreferenceMetadata) {
        super.bind(preference, metadata)
        preference.isPersistent = false
        preference.onPreferenceChangeListener = controller
        controller.updateState(preference)
    }

    override fun onResume(context: PreferenceLifecycleContext) {
        context.notifyPreferenceChange(key)
    }
}
