/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.look

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceScreen
import androidx.recyclerview.widget.RecyclerView
import com.android.settings.R
import com.android.settings.deviceinfo.StorageDashboardFragment
import com.android.settings.deviceinfo.TopLevelStoragePreferenceController
import com.android.settingslib.look.SettingsLook
import com.android.settingslib.widget.SettingsPreferenceGroupAdapter
import com.android.settingslib.widget.UntitledPreferenceCategory
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.CollapsingToolbarLayout

/**
 * What single pages have in a look and not in the stock one. This is done with the finished list
 * of a page, as builds with the apps of Google have XML files of their own for these pages.
 */
object LookPages {
    private const val DISPLAY = "display_settings_screen"
    private const val BATTERY = "power_usage_summary_screen"
    private const val ABOUT = "my_device_info_pref_screen"

    private const val FIRST = "top_level_settings"
    private const val SOUND = "sound_settings"

    private const val KEY_LIGHT_DARK = "look_light_dark"
    private const val KEY_BATTERY_CARD = "battery_header"
    private const val KEY_SOUND_CARDS = "look_sound_cards"
    private const val KEY_SOUND_HIDDEN = "look_sound_hidden_rows"
    private const val KEY_ACCOUNT_CARD = "look_account_card"
    private const val KEY_ACCOUNTS = "top_level_account_category"
    private const val KEY_ABOUT_HEADER = "look_about_header"
    private const val KEY_ABOUT_STORAGE = "look_about_storage"
    private const val KEY_ABOUT_FIRST = "basic_info_category"
    private val ABOUT_VERSIONS = listOf("firmware_version", "build_number")

    // After the three rows that the first card of the page has in the XML file.
    private const val ORDER_ABOUT_STORAGE = 10
    private const val ORDER_FIRST = -1000
    private const val ORDER_ABOUT_CARDS = -900
    private const val ORDER_LAST = 1000

    /** Changes [screen] before anything else uses its rows. Nothing happens in the stock look. */
    @JvmStatic
    fun prepare(screen: PreferenceScreen?) {
        if (screen == null || SettingsLook.of(screen.context) == SettingsLook.STOCK) return
        when (screen.key) {
            DISPLAY -> addOnce(screen, KEY_LIGHT_DARK) { LightDarkPreference(screen.context) }
            BATTERY -> replaceBatteryHeader(screen)
            ABOUT -> prepareAbout(screen)
            SOUND -> prepareSound(screen)
            FIRST -> prepareFirst(screen)
        }
        LookIcons.prepare(screen)
    }

    private fun addOnce(screen: PreferenceScreen, key: String, create: () -> Preference) {
        if (screen.findPreference<Preference>(key) != null) return
        screen.addPreference(
            create().apply {
                this.key = key
                order = ORDER_FIRST
                isPersistent = false
            })
    }

    private fun replaceBatteryHeader(screen: PreferenceScreen) {
        val stock = screen.findPreference<Preference>(KEY_BATTERY_CARD) ?: return
        if (stock is BatteryCardPreference) return
        val parent = stock.parent ?: return
        parent.removePreference(stock)
        parent.addPreference(
            BatteryCardPreference(screen.context).apply {
                key = stock.key
                order = stock.order
                isSelectable = false
            })
    }

    /** Hides the rows of three sounds in a group of their own, as the cards stand for them. */
    private fun prepareSound(screen: PreferenceScreen) {
        if (SettingsLook.of(screen.context) != SettingsLook.HYPER_OS) return
        if (screen.findPreference<Preference>(KEY_SOUND_CARDS) != null) return
        val rows = SoundCardsPreference.KEYS.mapNotNull { screen.findPreference<Preference>(it) }
        if (rows.isEmpty()) return
        val hidden =
            PreferenceCategory(screen.context).apply {
                key = KEY_SOUND_HIDDEN
                isVisible = false
            }
        screen.addPreference(hidden)
        val rest = rows.first().parent?.takeIf { it !== screen }
        rows.forEachIndexed { index, row -> moveTo(hidden, row, index) }
        addOnce(screen, KEY_SOUND_CARDS) { SoundCardsPreference(screen.context, rows, rest) }
    }

    private fun prepareFirst(screen: PreferenceScreen) {
        val look = SettingsLook.of(screen.context)
        FirstPage.arrange(screen, look)
        val accounts = screen.findPreference<PreferenceCategory>(KEY_ACCOUNTS) ?: return
        val hasCard =
            look == SettingsLook.ONE_UI && AccountCardPreference.isUseful(screen.context)
        if (hasCard && accounts.findPreference<Preference>(KEY_ACCOUNT_CARD) == null) {
            accounts.addPreference(
                AccountCardPreference(screen.context).apply { key = KEY_ACCOUNT_CARD })
        } else if (look == SettingsLook.HYPER_OS) {
            // There the accounts come last. An empty card would leave a gap at the top.
            accounts.order = ORDER_LAST
        }
    }

    private fun prepareAbout(screen: PreferenceScreen) {
        addOnce(screen, KEY_ABOUT_HEADER) { AboutHeaderPreference(screen.context) }
        val first = screen.findPreference<PreferenceCategory>(KEY_ABOUT_FIRST) ?: return
        if (first.findPreference<Preference>(KEY_ABOUT_STORAGE) != null) return
        // The first card is what the phone is. It has no title in these systems.
        first.title = null
        val storage =
            StorageRowPreference(screen.context).apply {
                key = KEY_ABOUT_STORAGE
                order = ORDER_ABOUT_STORAGE
                setTitle(R.string.storage_settings)
                fragment = StorageDashboardFragment::class.java.name
            }
        first.addPreference(storage)
        TopLevelStoragePreferenceController(screen.context, KEY_ABOUT_STORAGE).updateState(storage)
        val hasCardForEach = SettingsLook.of(screen.context) == SettingsLook.HYPER_OS
        first.order = ORDER_ABOUT_CARDS
        ABOUT_VERSIONS.forEachIndexed { index, key ->
            val version = screen.findPreference<Preference>(key) ?: return@forEachIndexed
            val card =
                if (!hasCardForEach) first
                else {
                    UntitledPreferenceCategory(screen.context).also {
                        it.key = "look_about_card_$key"
                        it.order = ORDER_ABOUT_CARDS + 1 + index
                        screen.addPreference(it)
                    }
                }
            moveTo(card, version, ORDER_ABOUT_STORAGE + 1 + index)
        }
    }

    private fun moveTo(group: PreferenceGroup, preference: Preference, order: Int) {
        preference.parent?.removePreference(preference)
        preference.order = order
        group.addPreference(preference)
    }

    /** Makes the cards of the page about the phone see-through, before its rows are made. */
    @JvmStatic
    fun styleAbout(activity: Activity) {
        if (hasSky(activity)) activity.theme.applyStyle(R.style.ThemeOverlay_LookAbout, true)
    }

    /** Puts the moving colors behind [list] and lets its values have two lines. */
    @JvmStatic
    fun decorateAbout(activity: Activity, list: RecyclerView) {
        if (SettingsLook.of(activity) == SettingsLook.STOCK) return
        (list.adapter as? SettingsPreferenceGroupAdapter)?.mayValuesWrap = true
        if (!hasSky(activity)) return

        // Behind everything else of the window, so that it also reaches below the system bars.
        val window = activity.window.decorView as ViewGroup
        if (window.findViewById<AboutSkyView>(R.id.look_about_sky) == null) {
            window.addView(
                AboutSkyView(activity).apply { id = R.id.look_about_sky },
                0,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        activity
            .findViewById<CollapsingToolbarLayout>(
                com.android.settingslib.collapsingtoolbar.R.id.collapsing_toolbar)
            ?.setContentScrim(null)
        activity
            .findViewById<View>(
                com.android.settingslib.widget.theme.R.id.settingslib_look_fade)
            ?.visibility = View.GONE
        // The name of the system takes the place of the large title.
        activity.findViewById<AppBarLayout>(R.id.app_bar)?.setExpanded(false, false)
        list.isNestedScrollingEnabled = false
    }

    private fun hasSky(activity: Activity) = SettingsLook.of(activity) == SettingsLook.HYPER_OS
}
