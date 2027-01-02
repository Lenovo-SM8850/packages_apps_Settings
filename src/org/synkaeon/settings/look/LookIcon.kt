/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.look

import androidx.annotation.DrawableRes
import com.android.settings.R
import com.android.settingslib.look.SettingsLook

/**
 * What an icon stands for, and its drawing in each look, or 0 where that system has no such row.
 * The drawings are our own. They have the shape, the colors and the weight of the system.
 */
enum class LookIcon(
    @DrawableRes private val hyperOs: Int = 0,
    @DrawableRes private val oneUi: Int = 0,
    @DrawableRes private val colorOs: Int = 0,
) {
    ABOUT(
        hyperOs = R.drawable.look_icon_hyperos_about,
        oneUi = R.drawable.look_icon_oneui_about,
        colorOs = R.drawable.look_icon_coloros_about,
    ),
    ACCESSIBILITY(
        hyperOs = R.drawable.look_icon_hyperos_accessibility,
        oneUi = R.drawable.look_icon_oneui_accessibility,
        colorOs = R.drawable.look_icon_coloros_accessibility,
    ),
    ACCOUNTS(
        hyperOs = R.drawable.look_icon_hyperos_accounts,
        oneUi = R.drawable.look_icon_oneui_accounts,
        colorOs = R.drawable.look_icon_coloros_accounts,
    ),
    ACCOUNTS_BACKUP(
        hyperOs = R.drawable.look_icon_hyperos_accounts_backup,
        oneUi = R.drawable.look_icon_oneui_accounts_backup,
        colorOs = R.drawable.look_icon_coloros_accounts_backup,
    ),
    AEONLAB(
        hyperOs = R.drawable.look_icon_hyperos_aeonlab,
        oneUi = R.drawable.look_icon_oneui_aeonlab,
        colorOs = R.drawable.look_icon_coloros_aeonlab,
    ),
    ANNOUNCE(
        hyperOs = R.drawable.look_icon_hyperos_announce,
        oneUi = R.drawable.look_icon_oneui_announce,
        colorOs = R.drawable.look_icon_coloros_announce,
    ),
    APPS(
        hyperOs = R.drawable.look_icon_hyperos_apps,
        oneUi = R.drawable.look_icon_oneui_apps,
        colorOs = R.drawable.look_icon_coloros_apps,
    ),
    BATTERY(
        hyperOs = R.drawable.look_icon_hyperos_battery,
        oneUi = R.drawable.look_icon_oneui_battery,
        colorOs = R.drawable.look_icon_coloros_battery,
    ),
    BLUETOOTH(
        hyperOs = R.drawable.look_icon_hyperos_bluetooth,
        oneUi = R.drawable.look_icon_oneui_bluetooth,
        colorOs = R.drawable.look_icon_coloros_bluetooth,
    ),
    CHANGED(
        hyperOs = R.drawable.look_icon_hyperos_changed,
        oneUi = R.drawable.look_icon_oneui_changed,
        colorOs = R.drawable.look_icon_coloros_changed,
    ),
    CHAT(
        hyperOs = R.drawable.look_icon_hyperos_chat,
        oneUi = R.drawable.look_icon_oneui_chat,
        colorOs = R.drawable.look_icon_coloros_chat,
    ),
    CODE(
        hyperOs = R.drawable.look_icon_hyperos_code,
        oneUi = R.drawable.look_icon_oneui_code,
        colorOs = R.drawable.look_icon_coloros_code,
    ),
    COMMUNAL(
        hyperOs = R.drawable.look_icon_hyperos_communal,
        oneUi = R.drawable.look_icon_oneui_communal,
        colorOs = R.drawable.look_icon_coloros_communal,
    ),
    CONNECTED_DEVICES(
        hyperOs = R.drawable.look_icon_hyperos_connected_devices,
        oneUi = R.drawable.look_icon_oneui_connected_devices,
        colorOs = R.drawable.look_icon_coloros_connected_devices,
    ),
    DISPLAY(
        hyperOs = R.drawable.look_icon_hyperos_display,
        oneUi = R.drawable.look_icon_oneui_display,
        colorOs = R.drawable.look_icon_coloros_display,
    ),
    EMERGENCY(
        hyperOs = R.drawable.look_icon_hyperos_emergency,
        oneUi = R.drawable.look_icon_oneui_emergency,
        colorOs = R.drawable.look_icon_coloros_emergency,
    ),
    FONTS(
        hyperOs = R.drawable.look_icon_hyperos_fonts,
        oneUi = R.drawable.look_icon_oneui_fonts,
        colorOs = R.drawable.look_icon_coloros_fonts,
    ),
    GESTURES(
        hyperOs = R.drawable.look_icon_hyperos_gestures,
        oneUi = R.drawable.look_icon_oneui_gestures,
        colorOs = R.drawable.look_icon_coloros_gestures,
    ),
    GOOGLE(
        hyperOs = R.drawable.look_icon_hyperos_google,
        oneUi = R.drawable.look_icon_oneui_google,
        colorOs = R.drawable.look_icon_coloros_google,
    ),
    HOME_SCREEN(
        hyperOs = R.drawable.look_icon_hyperos_home_screen,
        oneUi = R.drawable.look_icon_oneui_home_screen,
        colorOs = R.drawable.look_icon_coloros_home_screen,
    ),
    INFO(
        hyperOs = R.drawable.look_icon_hyperos_info,
        oneUi = R.drawable.look_icon_oneui_info,
        colorOs = R.drawable.look_icon_coloros_info,
    ),
    ISSUES(
        hyperOs = R.drawable.look_icon_hyperos_issues,
        oneUi = R.drawable.look_icon_oneui_issues,
        colorOs = R.drawable.look_icon_coloros_issues,
    ),
    LIVE(
        hyperOs = R.drawable.look_icon_hyperos_live,
        oneUi = R.drawable.look_icon_oneui_live,
        colorOs = R.drawable.look_icon_coloros_live,
    ),
    LOCATION(
        hyperOs = R.drawable.look_icon_hyperos_location,
        oneUi = R.drawable.look_icon_oneui_location,
        colorOs = R.drawable.look_icon_coloros_location,
    ),
    LOCK_SCREEN(
        hyperOs = R.drawable.look_icon_hyperos_lock_screen,
        oneUi = R.drawable.look_icon_oneui_lock_screen,
        colorOs = R.drawable.look_icon_coloros_lock_screen,
    ),
    MISC(
        hyperOs = R.drawable.look_icon_hyperos_misc,
        oneUi = R.drawable.look_icon_oneui_misc,
        colorOs = R.drawable.look_icon_coloros_misc,
    ),
    MODES(
        hyperOs = R.drawable.look_icon_hyperos_modes,
        oneUi = R.drawable.look_icon_oneui_modes,
        colorOs = R.drawable.look_icon_coloros_modes,
    ),
    MOTION(
        hyperOs = R.drawable.look_icon_hyperos_motion,
        oneUi = R.drawable.look_icon_oneui_motion,
        colorOs = R.drawable.look_icon_coloros_motion,
    ),
    NETWORK(
        hyperOs = R.drawable.look_icon_hyperos_network,
        oneUi = R.drawable.look_icon_oneui_network,
        colorOs = R.drawable.look_icon_coloros_network,
    ),
    NEWS(
        hyperOs = R.drawable.look_icon_hyperos_news,
        oneUi = R.drawable.look_icon_oneui_news,
        colorOs = R.drawable.look_icon_coloros_news,
    ),
    NOTIFICATIONS(
        hyperOs = R.drawable.look_icon_hyperos_notifications,
        oneUi = R.drawable.look_icon_oneui_notifications,
        colorOs = R.drawable.look_icon_coloros_notifications,
    ),
    OTHER(
        hyperOs = R.drawable.look_icon_hyperos_other,
        oneUi = R.drawable.look_icon_oneui_other,
        colorOs = R.drawable.look_icon_coloros_other,
    ),
    PERSONAL_CONTEXT(
        hyperOs = R.drawable.look_icon_hyperos_personal_context,
        oneUi = R.drawable.look_icon_oneui_personal_context,
        colorOs = R.drawable.look_icon_coloros_personal_context,
    ),
    POWER_MENU(
        hyperOs = R.drawable.look_icon_hyperos_power_menu,
        oneUi = R.drawable.look_icon_oneui_power_menu,
        colorOs = R.drawable.look_icon_coloros_power_menu,
    ),
    PRIVACY(
        hyperOs = R.drawable.look_icon_hyperos_privacy,
        oneUi = R.drawable.look_icon_oneui_privacy,
        colorOs = R.drawable.look_icon_coloros_privacy,
    ),
    QUICK_SETTINGS(
        hyperOs = R.drawable.look_icon_hyperos_quick_settings,
        oneUi = R.drawable.look_icon_oneui_quick_settings,
        colorOs = R.drawable.look_icon_coloros_quick_settings,
    ),
    RESTORE(
        hyperOs = R.drawable.look_icon_hyperos_restore,
        oneUi = R.drawable.look_icon_oneui_restore,
        colorOs = R.drawable.look_icon_coloros_restore,
    ),
    SAFETY_CENTER(
        hyperOs = R.drawable.look_icon_hyperos_safety_center,
        oneUi = R.drawable.look_icon_oneui_safety_center,
        colorOs = R.drawable.look_icon_coloros_safety_center,
    ),
    SEARCH(
        hyperOs = R.drawable.look_icon_hyperos_search,
        oneUi = R.drawable.look_icon_oneui_search,
        colorOs = R.drawable.look_icon_coloros_search,
    ),
    SECURITY(
        hyperOs = R.drawable.look_icon_hyperos_security,
        oneUi = R.drawable.look_icon_oneui_security,
        colorOs = R.drawable.look_icon_coloros_security,
    ),
    SOUND(
        hyperOs = R.drawable.look_icon_hyperos_sound,
        oneUi = R.drawable.look_icon_oneui_sound,
        colorOs = R.drawable.look_icon_coloros_sound,
    ),
    SPOOFING(
        hyperOs = R.drawable.look_icon_hyperos_spoofing,
        oneUi = R.drawable.look_icon_oneui_spoofing,
        colorOs = R.drawable.look_icon_coloros_spoofing,
    ),
    STATUS_BAR(
        hyperOs = R.drawable.look_icon_hyperos_status_bar,
        oneUi = R.drawable.look_icon_oneui_status_bar,
        colorOs = R.drawable.look_icon_coloros_status_bar,
    ),
    STORAGE(
        hyperOs = R.drawable.look_icon_hyperos_storage,
        oneUi = R.drawable.look_icon_oneui_storage,
        colorOs = R.drawable.look_icon_coloros_storage,
    ),
    SUPERVISION(
        hyperOs = R.drawable.look_icon_hyperos_supervision,
        oneUi = R.drawable.look_icon_oneui_supervision,
        colorOs = R.drawable.look_icon_coloros_supervision,
    ),
    SUPPORT(
        hyperOs = R.drawable.look_icon_hyperos_support,
        oneUi = R.drawable.look_icon_oneui_support,
        colorOs = R.drawable.look_icon_coloros_support,
    ),
    SYSTEM(
        hyperOs = R.drawable.look_icon_hyperos_system,
        oneUi = R.drawable.look_icon_oneui_system,
        colorOs = R.drawable.look_icon_coloros_system,
    ),
    SYSTEM_STYLE(
        hyperOs = R.drawable.look_icon_hyperos_system_style,
        oneUi = R.drawable.look_icon_oneui_system_style,
        colorOs = R.drawable.look_icon_coloros_system_style,
    ),
    THEMES(
        hyperOs = R.drawable.look_icon_hyperos_themes,
        oneUi = R.drawable.look_icon_oneui_themes,
        colorOs = R.drawable.look_icon_coloros_themes,
    ),
    VOLUME_PANEL(
        hyperOs = R.drawable.look_icon_hyperos_volume_panel,
        oneUi = R.drawable.look_icon_oneui_volume_panel,
        colorOs = R.drawable.look_icon_coloros_volume_panel,
    ),
    WALLPAPER(
        hyperOs = R.drawable.look_icon_hyperos_wallpaper,
        oneUi = R.drawable.look_icon_oneui_wallpaper,
        colorOs = R.drawable.look_icon_coloros_wallpaper,
    ),
    WELLBEING(
        hyperOs = R.drawable.look_icon_hyperos_wellbeing,
        oneUi = R.drawable.look_icon_oneui_wellbeing,
        colorOs = R.drawable.look_icon_coloros_wellbeing,
    ),
    WIFI(
        hyperOs = R.drawable.look_icon_hyperos_wifi,
        oneUi = R.drawable.look_icon_oneui_wifi,
        colorOs = R.drawable.look_icon_coloros_wifi,
    ),
    AIRPLANE(
        hyperOs = R.drawable.look_icon_hyperos_airplane,
    ),
    AUDIO(
        oneUi = R.drawable.look_icon_oneui_audio,
    ),
    AUTO_CONNECT(
        hyperOs = R.drawable.look_icon_hyperos_auto_connect,
    ),
    CALLS_SMS(
        hyperOs = R.drawable.look_icon_hyperos_calls_sms,
    ),
    CAPTIONS(
        oneUi = R.drawable.look_icon_oneui_captions,
    ),
    COLOR_MOTION(
        oneUi = R.drawable.look_icon_oneui_color_motion,
    ),
    DATA_SAVER(
        hyperOs = R.drawable.look_icon_hyperos_data_saver,
    ),
    DNS(
        hyperOs = R.drawable.look_icon_hyperos_dns,
    ),
    FLASH(
        oneUi = R.drawable.look_icon_oneui_flash,
    ),
    HEARING(
        oneUi = R.drawable.look_icon_oneui_hearing,
    ),
    HOTSPOT(
        hyperOs = R.drawable.look_icon_hyperos_hotspot,
    ),
    KEYBOARD(
        oneUi = R.drawable.look_icon_oneui_keyboard,
    ),
    MAGNIFICATION(
        oneUi = R.drawable.look_icon_oneui_magnification,
    ),
    POINTER(
        oneUi = R.drawable.look_icon_oneui_pointer,
    ),
    SPEECH(
        oneUi = R.drawable.look_icon_oneui_speech,
    ),
    TEXT_SIZE(
        oneUi = R.drawable.look_icon_oneui_text_size,
    ),
    TOUCH(
        oneUi = R.drawable.look_icon_oneui_touch,
    ),
    VIBRATION(
        oneUi = R.drawable.look_icon_oneui_vibration,
    ),
    VPN(
        hyperOs = R.drawable.look_icon_hyperos_vpn,
    );

    /** The drawing of this icon in [look], or 0 if there is none. */
    @DrawableRes
    fun drawableOf(look: SettingsLook): Int =
        when (look) {
            SettingsLook.STOCK -> 0
            SettingsLook.HYPER_OS -> hyperOs
            SettingsLook.ONE_UI -> oneUi
            SettingsLook.COLOR_OS -> colorOs
        }
}
