/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.look

import android.graphics.Color
import androidx.annotation.ColorInt
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceScreen
import com.android.settingslib.look.SettingsLook

/**
 * The cards of the first page in the order that each system has, as far as we have its rows, and
 * the colors of their icons. Rows that other apps add stay in the card that they ask for.
 */
object FirstPage {
    private const val OWN = "top_level_synkaeon_category"
    private const val CONNECTIVITY = "top_level_connectivity_category"
    private const val PERSONALIZE = "top_level_personalize_category"
    private const val SECURITY = "top_level_security_privacy_category"
    private const val SYSTEM = "top_level_system_info_category"
    private const val SUPPORT = "top_level_support_category"

    // Below the card of the account, which Google builds have at the top.
    private const val ORDER_FIRST_CARD = -149

    private val CONNECTIONS =
        listOf("home_row_wifi", "home_row_bluetooth", "top_level_network",
            "top_level_connected_devices")
    private val PROTECTION =
        listOf("top_level_safety_center", "top_level_security", "top_level_privacy")
    private val ACCOUNTS = listOf("top_level_accounts", "top_level_accounts_and_backup")

    private val HYPER_OS =
        listOf(
            OWN to listOf("top_level_about_device", "top_level_aeonlab"),
            CONNECTIVITY to CONNECTIONS,
            PERSONALIZE to
                listOf("home_row_lock_screen", "top_level_notifications", "home_row_home_screen",
                    "top_level_display", "top_level_sound", "top_level_wallpaper",
                    "top_level_priority_modes", "top_level_communal"),
            SECURITY to
                listOf("top_level_emergency") + PROTECTION +
                    listOf("top_level_location", "top_level_apps", "top_level_battery",
                        "top_level_storage"),
            SYSTEM to
                listOf("top_level_supervision") + ACCOUNTS +
                    listOf("top_level_accessibility", "top_level_personal_context",
                        "top_level_system"),
            SUPPORT to listOf("top_level_support"),
        )

    private val ONE_UI =
        listOf(
            CONNECTIVITY to CONNECTIONS,
            PERSONALIZE to
                listOf("top_level_priority_modes", "top_level_sound", "top_level_notifications",
                    "top_level_display", "top_level_battery", "top_level_wallpaper",
                    "home_row_home_screen", "home_row_lock_screen", "top_level_communal"),
            SECURITY to
                PROTECTION + listOf("top_level_location", "top_level_emergency") + ACCOUNTS,
            OWN to listOf("top_level_aeonlab"),
            SYSTEM to
                listOf("top_level_supervision", "top_level_storage", "top_level_apps",
                    "top_level_personal_context", "top_level_system", "top_level_accessibility"),
            SUPPORT to listOf("top_level_support", "top_level_about_device"),
        )

    private val COLOR_OS =
        listOf(
            CONNECTIVITY to CONNECTIONS,
            PERSONALIZE to
                listOf("top_level_wallpaper", "home_row_home_screen", "home_row_lock_screen",
                    "top_level_display", "top_level_sound", "top_level_notifications",
                    "top_level_priority_modes", "top_level_communal"),
            SECURITY to
                PROTECTION +
                    listOf("top_level_emergency", "top_level_location", "top_level_supervision"),
            OWN to
                listOf("top_level_apps", "top_level_battery", "top_level_storage",
                    "top_level_aeonlab", "top_level_accessibility"),
            SYSTEM to
                listOf("top_level_system", "top_level_about_device") + ACCOUNTS +
                    listOf("top_level_personal_context"),
            SUPPORT to listOf("top_level_support"),
        )

    /** The cards of [look] with their rows, by the keys of both. */
    fun cardsOf(look: SettingsLook): List<Pair<String, List<String>>> =
        when (look) {
            SettingsLook.STOCK -> emptyList()
            SettingsLook.COLOR_OS -> COLOR_OS
            SettingsLook.ONE_UI -> ONE_UI
            SettingsLook.HYPER_OS -> HYPER_OS
        }

    /** Sorts the rows of [screen]. A card that the page does not have leaves its rows alone. */
    fun arrange(screen: PreferenceScreen, look: SettingsLook) {
        cardsOf(look).forEachIndexed { index, (key, rows) ->
            val card = screen.findPreference<PreferenceCategory>(key) ?: return@forEachIndexed
            card.order = ORDER_FIRST_CARD + index
            rows.forEachIndexed { place, rowKey ->
                val row = screen.findPreference<Preference>(rowKey)
                if (row != null) {
                    row.parent?.removePreference(row)
                    // Before the rows of other apps, which bring an order of their own.
                    row.order = ORDER_FIRST_ROW + place
                    card.addPreference(row)
                }
            }
        }
    }

    /** The card with the accounts that other apps add. */
    const val KEY_ACCOUNTS = "top_level_account_category"

    // Their controllers choose between texts that all only describe the page.
    private val DESCRIBED =
        setOf("top_level_network", "top_level_aeonlab", "top_level_display", "top_level_accounts",
            "top_level_connected_devices")

    /** Whether the summary of the row with [key] is never a state of the phone. */
    @JvmStatic
    fun isAlwaysDescribed(key: String?): Boolean = key in DESCRIBED

    private const val ORDER_FIRST_ROW = -1000

    private const val GROUP_LINK = 0
    private const val GROUP_MOBILE = 1
    private const val GROUP_SOUND = 2
    private const val GROUP_NOTIFICATION = 3
    private const val GROUP_DISPLAY = 4
    private const val GROUP_WALLPAPER = 5
    private const val GROUP_HOME = 6
    private const val GROUP_LOCK = 7
    private const val GROUP_SECURITY = 8
    private const val GROUP_LOCATION = 9
    private const val GROUP_EMERGENCY = 10
    private const val GROUP_APPS = 11
    private const val GROUP_BATTERY = 12
    private const val GROUP_ACCOUNT = 13
    private const val GROUP_WELLBEING = 14
    private const val GROUP_ACCESSIBILITY = 15
    private const val GROUP_SYSTEM = 16
    private const val GROUP_ABOUT = 17
    private const val GROUP_EXTRA = 18
    private const val GROUP_MODES = 19

    private val GROUPS =
        mapOf(
            "home_row_wifi" to GROUP_LINK,
            "home_row_bluetooth" to GROUP_LINK,
            "top_level_connected_devices" to GROUP_LINK,
            "top_level_network" to GROUP_MOBILE,
            "top_level_sound" to GROUP_SOUND,
            "top_level_notifications" to GROUP_NOTIFICATION,
            "top_level_display" to GROUP_DISPLAY,
            "top_level_communal" to GROUP_DISPLAY,
            "top_level_wallpaper" to GROUP_WALLPAPER,
            "home_row_home_screen" to GROUP_HOME,
            "home_row_lock_screen" to GROUP_LOCK,
            "top_level_safety_center" to GROUP_SECURITY,
            "top_level_security" to GROUP_SECURITY,
            "top_level_privacy" to GROUP_SECURITY,
            "top_level_location" to GROUP_LOCATION,
            "top_level_emergency" to GROUP_EMERGENCY,
            "top_level_apps" to GROUP_APPS,
            "top_level_battery" to GROUP_BATTERY,
            "top_level_accounts" to GROUP_ACCOUNT,
            "top_level_accounts_and_backup" to GROUP_ACCOUNT,
            "top_level_supervision" to GROUP_WELLBEING,
            "top_level_accessibility" to GROUP_ACCESSIBILITY,
            "top_level_storage" to GROUP_SYSTEM,
            "top_level_system" to GROUP_SYSTEM,
            "top_level_about_device" to GROUP_ABOUT,
            "top_level_aeonlab" to GROUP_EXTRA,
            "top_level_personal_context" to GROUP_EXTRA,
            "top_level_support" to GROUP_EXTRA,
            "top_level_priority_modes" to GROUP_MODES,
        )

    // In the order of the groups.
    private val HYPER_OS_COLORS =
        intArrayOf(
            0xFF4A80F7.toInt(), 0xFF61CA51.toInt(), 0xFFE64B3B.toInt(), 0xFF4A80F7.toInt(),
            0xFFF5BE44.toInt(), 0xFF7468F0.toInt(), 0xFF4A80F7.toInt(), 0xFF61CA51.toInt(),
            0xFF61CA51.toInt(), 0xFF4A80F7.toInt(), 0xFFE64B3B.toInt(), 0xFF4A80F7.toInt(),
            0xFF61CA51.toInt(), 0xFF4A80F7.toInt(), 0xFFF5BE44.toInt(), 0xFF4A80F7.toInt(),
            0xFF8F9CAE.toInt(), 0xFF8F9CAE.toInt(), 0xFF4A80F7.toInt(), 0xFF7468F0.toInt())
    private val ONE_UI_COLORS =
        intArrayOf(
            0xFF387AFF.toInt(), 0xFF387AFF.toInt(), 0xFF715AFF.toInt(), 0xFFE65B17.toInt(),
            0xFFA4D925.toInt(), 0xFFEC5881.toInt(), 0xFF387AFF.toInt(), 0xFF387AFF.toInt(),
            0xFF715AFF.toInt(), 0xFF715AFF.toInt(), 0xFFD93E36.toInt(), 0xFF387AFF.toInt(),
            0xFF65C23B.toInt(), 0xFF387AFF.toInt(), 0xFF65C23B.toInt(), 0xFF65C23B.toInt(),
            0xFF6868A3.toInt(), 0xFF6868A3.toInt(), 0xFFFDBE4E.toInt(), 0xFF715AFF.toInt())
    private val COLOR_OS_COLORS =
        intArrayOf(
            0xFF0080FF.toInt(), 0xFF00BD13.toInt(), 0xFF00BD13.toInt(), 0xFF0080FF.toInt(),
            0xFFFFB200.toInt(), 0xFFFF7700.toInt(), 0xFFFF7700.toInt(), 0xFFFF7700.toInt(),
            0xFF0080FF.toInt(), 0xFFFFB200.toInt(), 0xFFEB3B2F.toInt(), 0xFF00BD13.toInt(),
            0xFF00BD13.toInt(), 0xFF0080FF.toInt(), 0xFF0080FF.toInt(), 0xFFFF7700.toInt(),
            Color.GRAY, Color.GRAY, 0xFFFF7700.toInt(), 0xFF0080FF.toInt())

    /**
     * The color of [look] for the icon of the row with [key]. For a row of another app it is the
     * one that is closest to [own], the color that the app gave it.
     */
    @JvmStatic
    @ColorInt
    fun iconColor(look: SettingsLook, key: String?, @ColorInt own: Int): Int {
        val colors =
            when (look) {
                SettingsLook.ONE_UI -> ONE_UI_COLORS
                SettingsLook.COLOR_OS -> COLOR_OS_COLORS
                else -> HYPER_OS_COLORS
            }
        return GROUPS[key]?.let { colors[it] } ?: closest(colors, own)
    }

    private fun closest(colors: IntArray, own: Int): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(own, hsv)
        if (hsv[1] < MIN_SATURATION) return colors[GROUP_SYSTEM]
        val hue = hsv[0]
        return colors
            .filter { Color.colorToHSV(it, hsv); hsv[1] >= MIN_SATURATION * 2 }
            .minBy {
                Color.colorToHSV(it, hsv)
                val distance = Math.abs(hsv[0] - hue)
                minOf(distance, 360 - distance)
            }
    }

    private const val MIN_SATURATION = 0.12f
}
