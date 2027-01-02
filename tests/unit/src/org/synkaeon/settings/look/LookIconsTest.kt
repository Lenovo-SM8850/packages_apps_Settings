/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.look

import android.content.Context
import android.os.Looper
import android.view.ContextThemeWrapper
import androidx.annotation.StyleRes
import androidx.preference.Preference
import androidx.preference.PreferenceManager
import androidx.preference.PreferenceScreen
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.settings.R
import com.android.settingslib.drawer.CategoryKey
import com.android.settingslib.look.R as LookR
import com.android.settingslib.look.SettingsLook
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LookIconsTest {

    private val looks = SettingsLook.entries.filter { it != SettingsLook.STOCK }
    private val stock = contextWith(0)
    private val hyperOs = contextWith(LookR.style.ThemeOverlay_SettingsLook_HyperOs)
    private val oneUi = contextWith(LookR.style.ThemeOverlay_SettingsLook_OneUi)

    private fun contextWith(@StyleRes look: Int): Context =
        ContextThemeWrapper(
                ApplicationProvider.getApplicationContext<Context>(), R.style.Theme_SubSettings)
            .apply { if (look != 0) theme.applyStyle(look, true) }

    @Before
    fun setUp() {
        if (Looper.myLooper() == null) Looper.prepare()
    }

    private fun screen(context: Context, key: String, vararg rows: String): PreferenceScreen =
        PreferenceManager(context).createPreferenceScreen(context).apply {
            this.key = key
            for (row in rows) {
                addPreference(
                    Preference(context).apply {
                        this.key = row
                        setIcon(R.drawable.ic_settings_wifi_filled)
                    })
            }
        }

    private fun PreferenceScreen.hasIcon(key: String) =
        findPreference<Preference>(key)?.icon != null

    @Test
    fun iconOf_eachRowOfTheFirstPage_isItsOwn() {
        val rows = FirstPage.cardsOf(SettingsLook.HYPER_OS).flatMap { it.second }

        for (row in rows) {
            assertWithMessage(row).that(LookIcons.hasOwnIcon(row)).isTrue()
            assertWithMessage(row).that(LookIcons.iconOf(row)).isNotEqualTo(LookIcon.OTHER)
        }
        assertThat(rows.map { LookIcons.iconOf(it) }).containsNoDuplicates()
    }

    @Test
    fun drawableOf_eachKnownRow_isThereInEachLook() {
        for (icon in LookIcons.keys.map { LookIcons.iconOf(it) } + LookIcon.OTHER) {
            for (look in looks) {
                assertWithMessage("$icon in $look").that(icon.drawableOf(look)).isNotEqualTo(0)
            }
        }
    }

    @Test
    fun iconOf_rowOfAnotherApp_followsItsName() {
        val wellbeing =
            "dashboard_tile_pref_com.google.android.apps.wellbeing.settings.TopLevel"
        val google =
            "dashboard_tile_pref_com.google.android.gms.app.settings.GoogleSettingsIALink"

        assertThat(LookIcons.iconOf(wellbeing)).isEqualTo(LookIcon.WELLBEING)
        assertThat(LookIcons.iconOf(google)).isEqualTo(LookIcon.GOOGLE)
        assertThat(LookIcons.iconOf("dashboard_tile_pref_org.example.Main"))
            .isEqualTo(LookIcon.OTHER)
        assertThat(LookIcons.iconOf(null)).isEqualTo(LookIcon.OTHER)
    }

    @Test
    fun drawableFor_stock_isNull() {
        assertThat(LookIcons.drawableFor(stock, "top_level_sound")).isNull()
        assertThat(LookIcons.volumeFor(stock, "media_volume", 0)).isNull()
    }

    @Test
    fun iconOnPage_hasADrawingInTheLookOfThePage() {
        val looksOfPages =
            mapOf(
                "network_provider_and_internet_screen" to SettingsLook.HYPER_OS,
                "accessibility_settings_screen" to SettingsLook.ONE_UI)

        assertThat(LookIcons.pageRows.keys).isEqualTo(looksOfPages.keys)
        for ((page, look) in looksOfPages) {
            for (row in LookIcons.pageRows.getValue(page).keys) {
                val icon = LookIcons.iconOnPage(look, page, row)
                assertWithMessage(row).that(icon?.drawableOf(look)).isNotEqualTo(0)
            }
        }
    }

    @Test
    fun prepare_stock_keepsAllIcons() {
        val screen = screen(stock, "system_dashboard_screen", "reset_dashboard")
        val icon = screen.findPreference<Preference>("reset_dashboard")!!.icon

        LookIcons.prepare(screen)

        assertThat(screen.findPreference<Preference>("reset_dashboard")!!.icon)
            .isSameInstanceAs(icon)
    }

    @Test
    fun prepare_pageWithoutIcons_takesThem() {
        val screen = screen(hyperOs, "system_dashboard_screen", "reset_dashboard")

        LookIcons.prepare(screen)

        assertThat(screen.hasIcon("reset_dashboard")).isFalse()
    }

    @Test
    fun prepare_network_hasIconsInHyperOsOnly() {
        val page = "network_provider_and_internet_screen"
        val first = screen(hyperOs, page, "vpn_settings")
        val second = screen(oneUi, page, "vpn_settings")

        LookIcons.prepare(first)
        LookIcons.prepare(second)

        assertThat(first.hasIcon("vpn_settings")).isTrue()
        assertThat(second.hasIcon("vpn_settings")).isFalse()
    }

    @Test
    fun prepare_anotherPage_keepsItsIcons() {
        val screen = screen(hyperOs, "another_page", "add_mode")

        LookIcons.prepare(screen)

        assertThat(screen.hasIcon("add_mode")).isTrue()
    }

    @Test
    fun setTileIcon_keepsThoseOfTheFirstPageAndTheStockLook() {
        val row = Preference(hyperOs)

        assertThat(LookIcons.setTileIcon(row, CategoryKey.CATEGORY_HOMEPAGE)).isFalse()
        assertThat(LookIcons.setTileIcon(Preference(stock), CategoryKey.CATEGORY_SYSTEM))
            .isFalse()
        assertThat(LookIcons.setTileIcon(row, CategoryKey.CATEGORY_SYSTEM)).isTrue()
        assertThat(row.icon).isNull()
    }

    @Test
    fun volumeFor_look_hasOneForEachState() {
        for (stock in listOf(0, R.drawable.ic_media_stream, R.drawable.ic_media_stream_off)) {
            assertThat(LookIcons.volumeFor(hyperOs, "media_volume", stock)).isNotNull()
        }
    }
}
