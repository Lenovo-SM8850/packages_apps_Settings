/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.look

import android.content.Context
import android.graphics.drawable.Drawable
import android.provider.Settings
import android.util.TypedValue
import androidx.annotation.DrawableRes
import androidx.annotation.VisibleForTesting
import androidx.preference.Preference
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceScreen
import com.android.internal.R as InternalR
import com.android.settings.R
import com.android.settingslib.drawer.CategoryKey
import com.android.settingslib.look.SettingsLook

/**
 * Finds the icon of a row in a [SettingsLook] by the key of the row. In the stock look nothing here
 * changes an icon.
 */
object LookIcons {

    private val FIRST_PAGE =
        mapOf(
            "home_row_wifi" to LookIcon.WIFI,
            "home_row_bluetooth" to LookIcon.BLUETOOTH,
            "top_level_bluetooth" to LookIcon.BLUETOOTH,
            "top_level_network" to LookIcon.NETWORK,
            "top_level_connected_devices" to LookIcon.CONNECTED_DEVICES,
            "top_level_apps" to LookIcon.APPS,
            "top_level_notifications" to LookIcon.NOTIFICATIONS,
            "top_level_sound" to LookIcon.SOUND,
            "top_level_priority_modes" to LookIcon.MODES,
            "top_level_communal" to LookIcon.COMMUNAL,
            "top_level_display" to LookIcon.DISPLAY,
            "top_level_wallpaper" to LookIcon.WALLPAPER,
            "home_row_home_screen" to LookIcon.HOME_SCREEN,
            "home_row_lock_screen" to LookIcon.LOCK_SCREEN,
            "top_level_storage" to LookIcon.STORAGE,
            "top_level_battery" to LookIcon.BATTERY,
            "top_level_system" to LookIcon.SYSTEM,
            "top_level_about_device" to LookIcon.ABOUT,
            "top_level_safety_center" to LookIcon.SAFETY_CENTER,
            "top_level_security" to LookIcon.SECURITY,
            "top_level_privacy" to LookIcon.PRIVACY,
            "top_level_location" to LookIcon.LOCATION,
            "top_level_accounts" to LookIcon.ACCOUNTS,
            "top_level_accounts_and_backup" to LookIcon.ACCOUNTS_BACKUP,
            "top_level_supervision" to LookIcon.SUPERVISION,
            "top_level_wellbeing" to LookIcon.WELLBEING,
            "top_level_personal_context" to LookIcon.PERSONAL_CONTEXT,
            "top_level_emergency" to LookIcon.EMERGENCY,
            "top_level_accessibility" to LookIcon.ACCESSIBILITY,
            "top_level_support" to LookIcon.SUPPORT,
            "top_level_google" to LookIcon.GOOGLE,
            "top_level_aeonlab" to LookIcon.AEONLAB,
        )

    /** The start page of AeonLab. Its keys are short, so they only count on that page. */
    private val AEONLAB =
        mapOf(
            "about" to LookIcon.INFO,
            "system_style" to LookIcon.SYSTEM_STYLE,
            "changed_options" to LookIcon.CHANGED,
            "themes" to LookIcon.THEMES,
            "fonts_icons" to LookIcon.FONTS,
            "motion_sounds" to LookIcon.MOTION,
            "lock_screen" to LookIcon.LOCK_SCREEN,
            "home_screen" to LookIcon.HOME_SCREEN,
            "status_bar" to LookIcon.STATUS_BAR,
            "live_activities" to LookIcon.LIVE,
            "quick_settings" to LookIcon.QUICK_SETTINGS,
            "notifications" to LookIcon.NOTIFICATIONS,
            "volume_panel" to LookIcon.VOLUME_PANEL,
            "power_menu" to LookIcon.POWER_MENU,
            "gestures_buttons" to LookIcon.GESTURES,
            "miscellaneous" to LookIcon.MISC,
            "spoofing_hub" to LookIcon.SPOOFING,
            "backup_restore" to LookIcon.RESTORE,
        )

    /** Parts of the names of apps and activities that add a row. The first match counts. */
    private val WORDS =
        listOf(
            "wellbeing" to LookIcon.WELLBEING,
            "supervision" to LookIcon.SUPERVISION,
            "parental" to LookIcon.SUPERVISION,
            "family" to LookIcon.SUPERVISION,
            "kids" to LookIcon.SUPERVISION,
            "emergency" to LookIcon.EMERGENCY,
            "safetyhub" to LookIcon.EMERGENCY,
            "personalsafety" to LookIcon.EMERGENCY,
            "backup" to LookIcon.ACCOUNTS_BACKUP,
            "esim" to LookIcon.NETWORK,
            "dolby" to LookIcon.SOUND,
            "audio" to LookIcon.SOUND,
            "battery" to LookIcon.BATTERY,
            "display" to LookIcon.DISPLAY,
            "gesture" to LookIcon.GESTURES,
            "assistant" to LookIcon.PERSONAL_CONTEXT,
            "gemini" to LookIcon.PERSONAL_CONTEXT,
            "googlesettings" to LookIcon.GOOGLE,
            "com.google.android.gms" to LookIcon.GOOGLE,
        )

    /** HyperOS has most of these on its first page, each with an icon. */
    private val NETWORK_PAGE =
        mapOf(
            "internet_settings" to LookIcon.WIFI,
            "calls_and_sms" to LookIcon.CALLS_SMS,
            "mobile_network_list" to LookIcon.NETWORK,
            "airplane_mode_on" to LookIcon.AIRPLANE,
            "tether_settings" to LookIcon.HOTSPOT,
            "restrict_background_parent_entry" to LookIcon.DATA_SAVER,
            "vpn_settings" to LookIcon.VPN,
            "private_dns_settings" to LookIcon.DNS,
            "adaptive_connectivity" to LookIcon.AUTO_CONNECT,
            "cellular_security_network_internet" to LookIcon.SAFETY_CENTER,
        )

    /** One UI has an icon for each kind of help: seeing, hearing, touching. */
    private val ACCESSIBILITY_PAGE =
        mapOf(
            "text_reading_options_in_a11y" to LookIcon.TEXT_SIZE,
            "accessibility_color_and_motion" to LookIcon.COLOR_MOTION,
            "magnification_preference_screen" to LookIcon.MAGNIFICATION,
            "magnifier_preference" to LookIcon.MAGNIFICATION,
            "high_emission_frequency" to LookIcon.COLOR_MOTION,
            "tap_assistance_preference_screen" to LookIcon.TOUCH,
            "system_controls_preference_screen" to LookIcon.TOUCH,
            "vibration_preference_screen" to LookIcon.VIBRATION,
            "vibration_and_haptics" to LookIcon.VIBRATION,
            "pointer_and_touchpad" to LookIcon.POINTER,
            "physical_keyboard_a11y" to LookIcon.KEYBOARD,
            "live_caption" to LookIcon.CAPTIONS,
            "captioning_preference_screen" to LookIcon.CAPTIONS,
            "rtt_setting" to LookIcon.CAPTIONS,
            "toggle_audio_description" to LookIcon.AUDIO,
            "flash_notifications_preference_accessibility" to LookIcon.FLASH,
            "hearing_aid_preference" to LookIcon.HEARING,
            "audio_adjustment_preference_screen" to LookIcon.AUDIO,
            "tts_settings_preference" to LookIcon.SPEECH,
            "simple_mode_settings" to LookIcon.ACCESSIBILITY,
            "disability_support" to LookIcon.SUPPORT,
        )

    private val ABOUT_AEONLAB =
        mapOf(
            "about_changelog" to LookIcon.NEWS,
            "about_github" to LookIcon.CODE,
            "about_issues" to LookIcon.ISSUES,
            "about_discord" to LookIcon.CHAT,
            "about_x" to LookIcon.ANNOUNCE,
        )

    private const val NETWORK = "network_provider_and_internet_screen"
    private const val ACCESSIBILITY = "accessibility_settings_screen"

    /** Pages that have icons in the stock look, and none in the three systems. */
    private val PAGES_WITHOUT_ICONS =
        setOf(
            NETWORK,
            ACCESSIBILITY,
            "system_dashboard_screen",
            "connected_devices_desktop_screen",
            "device_dashboard_screen",
            "safety_and_emergency_screen",
            "configure_network_settings",
            "storage_dashboard_fragment",
        )

    /** The same for pages without a key of their own, by the keys of their rows. */
    private val ROWS_WITHOUT_ICONS =
        setOf(
            // Connection preferences
            "bluetooth_switchbar_screen",
            "audio_sharing_settings",
            "audio_streams_settings",
            "nfc_and_payment_settings",
            "wifi_display_settings",
            "thread_network_settings",
            "connected_device_printing",
            "associated_devices",
            // Storage
            "free_up_space",
            "toggle_asm",
            "pref_public_storage",
            "pref_images",
            "pref_videos",
            "pref_audio",
            "pref_apps",
            "pref_games",
            "pref_documents",
            "pref_other",
            "pref_trash",
            "pref_system",
            "temporary_files",
            // Live activities of AeonLab
            "ax_dynamic_bar_lyrics",
            "ax_dynamic_bar_compact_notifications",
            "dynamic_bar_guide",
        )
    private const val LIVE_ACTIVITY = "event_"

    /** The symbols beside the volume sliders, by those of the stock look. */
    private val VOLUME_BY_STOCK =
        mapOf(
            R.drawable.ic_media_stream to R.drawable.look_icon_volume_media,
            R.drawable.ic_media_stream_off to R.drawable.look_icon_volume_media_off,
            R.drawable.ic_local_phone_24_lib to R.drawable.look_icon_volume_call,
            R.drawable.ic_ring_volume to R.drawable.look_icon_volume_ring,
            R.drawable.ic_ring_volume_off to R.drawable.look_icon_volume_ring_off,
            R.drawable.ic_notifications to R.drawable.look_icon_volume_ring,
            R.drawable.ic_notifications_off_24dp to R.drawable.look_icon_volume_ring_off,
            R.drawable.ic_volume_ringer_vibrate to R.drawable.look_icon_volume_vibrate,
            InternalR.drawable.ic_audio_alarm to R.drawable.look_icon_volume_alarm,
            InternalR.drawable.ic_audio_alarm_mute to R.drawable.look_icon_volume_alarm_off,
            InternalR.drawable.ic_volume_voice_chat to R.drawable.look_icon_volume_assistant,
            InternalR.drawable.ic_volume_voice_chat_mute to
                R.drawable.look_icon_volume_assistant_off,
        )
    private val VOLUME_BY_KEY =
        mapOf(
            "media_volume" to R.drawable.look_icon_volume_media,
            "call_volume" to R.drawable.look_icon_volume_call,
            "ring_volume" to R.drawable.look_icon_volume_ring,
            "separate_ring_volume" to R.drawable.look_icon_volume_ring,
            "notification_volume" to R.drawable.look_icon_volume_ring,
            "alarm_volume" to R.drawable.look_icon_volume_alarm,
            "assistant_volume" to R.drawable.look_icon_volume_assistant,
        )

    /** What an icon pack for Settings can change on the first page. */
    private val STOCK_GLYPHS =
        mapOf(
            "home_row_wifi" to R.drawable.ic_settings_wifi_filled,
            "home_row_bluetooth" to R.drawable.ic_settings_bluetooth_expressive,
            "top_level_network" to R.drawable.ic_settings_wireless_expressive,
            "top_level_connected_devices" to R.drawable.ic_devices_other_expressive,
            "top_level_apps" to R.drawable.ic_apps_expressive,
            "top_level_notifications" to R.drawable.ic_notifications_expressive,
            "top_level_sound" to R.drawable.ic_volume_up_expressive,
            "top_level_priority_modes" to R.drawable.ic_zen_priority_modes_expressive,
            "top_level_display" to R.drawable.ic_settings_display_expressive,
            "top_level_wallpaper" to R.drawable.ic_settings_wallpaper_expressive,
            "home_row_home_screen" to R.drawable.ic_settings_home_screen_filled,
            "home_row_lock_screen" to R.drawable.ic_settings_lock_screen_filled,
            "top_level_storage" to R.drawable.ic_storage_expressive,
            "top_level_battery" to R.drawable.ic_settings_battery_expressive,
            "top_level_system" to R.drawable.ic_settings_system_dashboard_expressive,
            "top_level_about_device" to R.drawable.ic_settings_about_device_expressive,
            "top_level_safety_center" to R.drawable.ic_settings_safety_center_expressive,
            "top_level_security" to R.drawable.ic_settings_security_expressive,
            "top_level_privacy" to R.drawable.ic_settings_privacy_expressive,
            "top_level_location" to R.drawable.ic_settings_location_expressive,
            "top_level_accounts" to R.drawable.ic_settings_passwords_expressive,
            "top_level_accounts_and_backup" to
                R.drawable.ic_settings_accounts_and_backup_expressive,
            "top_level_emergency" to R.drawable.ic_settings_emergency_expressive,
            "top_level_accessibility" to R.drawable.ic_settings_accessibility_expressive,
            "top_level_support" to R.drawable.ic_help_expressive,
            "top_level_aeonlab" to R.drawable.ic_settings_aeonlab_expressive,
        )
    private const val ICON_PACK = "\"android.theme.customization.icon_pack.settings\""

    /** Whether the row with [key] is one that we know, and not one that an app added. */
    fun hasOwnIcon(key: String?): Boolean = key in FIRST_PAGE || key in AEONLAB

    /** The icon for a row of the first page or the start page of AeonLab. Each key has one. */
    @VisibleForTesting
    fun iconOf(key: String?): LookIcon {
        if (key == null) return LookIcon.OTHER
        FIRST_PAGE[key]?.let { return it }
        AEONLAB[key]?.let { return it }
        val name = key.lowercase()
        return WORDS.firstOrNull { (word, _) -> word in name }?.second ?: LookIcon.OTHER
    }

    /**
     * The drawing for the row with [key] in the look of [context]. Returns null in the stock look,
     * and if the user picked an icon pack that has this icon.
     */
    @JvmStatic
    fun drawableFor(context: Context, key: String?): Drawable? {
        val look = SettingsLook.of(context)
        if (look == SettingsLook.STOCK || isFromIconPack(context, key)) return null
        val icon = iconOf(key).drawableOf(look)
        return if (icon != 0) context.getDrawable(icon) else null
    }

    private fun isFromIconPack(context: Context, key: String?): Boolean {
        val glyph = STOCK_GLYPHS[key] ?: return false
        val packs =
            Settings.Secure.getString(
                context.contentResolver, Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES)
        if (packs == null || ICON_PACK !in packs) return false
        // A pack rarely has all icons. Those that it has come from another file than our own.
        return fileOf(context, glyph) != fileOf(context, R.drawable.look_icon_volume_media)
    }

    private fun fileOf(context: Context, @DrawableRes icon: Int): Int =
        TypedValue().also { context.resources.getValue(icon, it, true) }.assetCookie

    /** What the row with [key] has on the page with [pageKey], or null if [look] has no icon. */
    @VisibleForTesting
    fun iconOnPage(look: SettingsLook, pageKey: String?, key: String?): LookIcon? {
        ABOUT_AEONLAB[key]?.let { return it }
        return when {
            look == SettingsLook.HYPER_OS && pageKey == NETWORK ->
                NETWORK_PAGE[key] ?: LookIcon.OTHER
            look == SettingsLook.ONE_UI && pageKey == ACCESSIBILITY ->
                ACCESSIBILITY_PAGE[key] ?: LookIcon.OTHER
            else -> null
        }
    }

    private fun isChanged(pageKey: String?, key: String?): Boolean =
        pageKey in PAGES_WITHOUT_ICONS ||
            key in ROWS_WITHOUT_ICONS ||
            key in ABOUT_AEONLAB ||
            key?.startsWith(LIVE_ACTIVITY) == true

    /** Gives the rows of another page than the first one the icons of the look, or takes them. */
    fun prepare(screen: PreferenceScreen) {
        val look = SettingsLook.of(screen.context)
        if (look != SettingsLook.STOCK) prepare(screen, look, screen.key)
    }

    private fun prepare(group: PreferenceGroup, look: SettingsLook, pageKey: String?) {
        for (i in 0 until group.preferenceCount) {
            val row = group.getPreference(i)
            if (row is PreferenceGroup) prepare(row, look, pageKey)
            else if (row.icon != null && isChanged(pageKey, row.key)) {
                setIcon(row, iconOnPage(look, pageKey, row.key)?.drawableOf(look) ?: 0)
            }
        }
    }

    private fun setIcon(row: Preference, @DrawableRes icon: Int) {
        if (icon != 0) {
            row.setIcon(icon)
        } else {
            row.icon = null
            row.isIconSpaceReserved = false
        }
    }

    /**
     * Gives [row] the icon of the look. An app added it to the page for [category], and brings an
     * icon that does not belong to the look. Returns false if [row] keeps that one: in the stock
     * look and on the first page, where the row makes its own badge.
     */
    @JvmStatic
    fun setTileIcon(row: Preference, category: String?): Boolean {
        val look = SettingsLook.of(row.context)
        if (look == SettingsLook.STOCK || category == CategoryKey.CATEGORY_HOMEPAGE) return false
        val hasIcons =
            look == SettingsLook.HYPER_OS && category == CategoryKey.CATEGORY_NETWORK
        setIcon(row, if (hasIcons) iconOf(row.key).drawableOf(look) else 0)
        return true
    }

    /** Takes the icon of [row], which has none in a look. Returns false with the stock look. */
    @JvmStatic
    fun leavesOutIconOf(row: Preference): Boolean {
        if (SettingsLook.of(row.context) == SettingsLook.STOCK) return false
        setIcon(row, 0)
        return true
    }

    /**
     * The symbol beside the volume slider with [key], in the color of the second line. [stock] is
     * the one for its state in the stock look, or 0. Returns null to keep that one.
     */
    @JvmStatic
    fun volumeFor(context: Context, key: String?, @DrawableRes stock: Int): Drawable? {
        if (SettingsLook.of(context) == SettingsLook.STOCK) return null
        val icon = if (stock != 0) VOLUME_BY_STOCK[stock] else VOLUME_BY_KEY[key]
        return icon?.let { context.getDrawable(it) }
    }

    /** All keys with an icon of their own, for the tests. */
    @VisibleForTesting
    val keys: Set<String>
        get() = FIRST_PAGE.keys + AEONLAB.keys

    @VisibleForTesting
    val pageRows: Map<String, Map<String, LookIcon>>
        get() = mapOf(NETWORK to NETWORK_PAGE, ACCESSIBILITY to ACCESSIBILITY_PAGE)
}
