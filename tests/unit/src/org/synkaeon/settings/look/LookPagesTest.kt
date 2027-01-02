/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.look

import android.content.Context
import android.os.Looper
import android.view.ContextThemeWrapper
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceManager
import androidx.preference.PreferenceScreen
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.settings.R
import com.android.settingslib.deviceinfo.PrivateStorageInfo
import com.android.settingslib.look.R as LookR
import com.android.settingslib.widget.UsageProgressBarPreference
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LookPagesTest {

    private val stock =
        ContextThemeWrapper(
            ApplicationProvider.getApplicationContext<Context>(), R.style.Theme_SubSettings)
    private val look =
        ContextThemeWrapper(stock, R.style.Theme_SubSettings).apply {
            theme.applyStyle(LookR.style.ThemeOverlay_SettingsLook_HyperOs, true)
        }

    @Before
    fun setUp() {
        if (Looper.myLooper() == null) Looper.prepare()
    }

    private fun screen(context: Context, key: String): PreferenceScreen =
        PreferenceManager(context).createPreferenceScreen(context).apply { this.key = key }

    private fun PreferenceScreen.hasRow(key: String) = findPreference<Preference>(key) != null

    @Test
    fun prepare_stock_changesNothing() {
        for (key in listOf("display_settings_screen", "my_device_info_pref_screen")) {
            val screen = screen(stock, key)

            LookPages.prepare(screen)

            assertThat(screen.preferenceCount).isEqualTo(0)
        }
    }

    @Test
    fun prepare_display_addsThePicturesOnce() {
        val screen = screen(look, "display_settings_screen")

        LookPages.prepare(screen)
        LookPages.prepare(screen)

        assertThat(screen.preferenceCount).isEqualTo(1)
        assertThat(screen.hasRow("look_light_dark")).isTrue()
    }

    @Test
    fun prepare_battery_replacesTheHeaderAtItsPlace() {
        val screen = screen(look, "power_usage_summary_screen")
        screen.addPreference(
            UsageProgressBarPreference(look).apply {
                key = "battery_header"
                order = 3
            })

        LookPages.prepare(screen)

        val header = screen.findPreference<Preference>("battery_header")
        assertThat(header).isInstanceOf(BatteryCardPreference::class.java)
        assertThat(header!!.order).isEqualTo(3)
    }

    @Test
    fun prepare_about_keepsAllRows() {
        val screen = screen(look, "my_device_info_pref_screen")
        val first = PreferenceCategory(look).apply { key = "basic_info_category" }
        val details = PreferenceCategory(look).apply { key = "device_detail_category" }
        screen.addPreference(first)
        screen.addPreference(details)
        for (key in listOf("firmware_version", "build_number", "imei_info")) {
            details.addPreference(Preference(look).apply { this.key = key })
        }

        LookPages.prepare(screen)

        // Each version has a card of its own in HyperOS.
        assertThat(screen.findPreference<Preference>("firmware_version")!!.parent!!.preferenceCount)
            .isEqualTo(1)
        assertThat(screen.findPreference<Preference>("build_number")).isNotNull()
        assertThat(details.findPreference<Preference>("imei_info")).isNotNull()
        assertThat(screen.hasRow("look_about_header")).isTrue()
    }

    private fun soundScreen(context: Context): PreferenceScreen {
        val screen = screen(context, "sound_settings")
        val sounds = PreferenceCategory(context).apply { key = "sound_patterns_category" }
        screen.addPreference(sounds)
        for (key in listOf("phone_ringtone", "ringtone2", "notification_ringtone", "alarm_ringtone")) {
            sounds.addPreference(Preference(context).apply { this.key = key })
        }
        return screen
    }

    @Test
    fun prepare_sound_hyperOsKeepsTheRowsBehindTheCards() {
        val screen = soundScreen(look)

        LookPages.prepare(screen)
        LookPages.prepare(screen)

        assertThat(screen.hasRow("look_sound_cards")).isTrue()
        val hidden = screen.findPreference<PreferenceCategory>("look_sound_hidden_rows")!!
        assertThat(hidden.isVisible).isFalse()
        assertThat(hidden.preferenceCount).isEqualTo(3)
        // The second SIM card has no card, so its row stays.
        val rest = screen.findPreference<PreferenceCategory>("sound_patterns_category")!!
        assertThat(rest.preferenceCount).isEqualTo(1)
    }

    @Test
    fun soundCards_useTheVisibleRowOfEachSound() {
        val rows = SoundCardsPreference.KEYS.map { Preference(look).apply { key = it } }
        fun hide(key: String) = rows.first { it.key == key }.run { isVisible = false }
        hide("phone_ringtone")
        hide("notification_ringtone")

        assertThat(SoundCardsPreference.shownKeys(rows))
            .containsExactly("pixel_phone_notification", "pixel_phone_ringtone", "alarm_ringtone")
            .inOrder()

        hide("pixel_phone_ringtone")
        assertThat(SoundCardsPreference.shownKeys(rows))
            .containsExactly("pixel_phone_notification", "alarm_ringtone")
            .inOrder()
    }

    @Test
    fun layoutFor_hasTheIconWhereTheSystemHasIt() {
        assertThat(VolumeLook.layoutFor(stock)).isEqualTo(R.layout.preference_volume_slider)
        assertThat(VolumeLook.layoutFor(look)).isEqualTo(R.layout.look_volume_slider_icon_above)
    }

    @Test
    fun prepare_sound_otherLooksKeepTheList() {
        val screen = soundScreen(stock)

        LookPages.prepare(screen)

        assertThat(screen.hasRow("look_sound_cards")).isFalse()
        assertThat(screen.preferenceCount).isEqualTo(1)
    }

    @Test
    fun percentOf_isWhatIsUsed() {
        assertThat(StorageRowPreference.percentOf(PrivateStorageInfo(25, 100))).isEqualTo(75)
        // Without a size there is no bar.
        assertThat(StorageRowPreference.percentOf(PrivateStorageInfo(0, 0))).isLessThan(0)
    }

    @Test
    fun filledPart_startsAtTheStartOfTheLine() {
        assertThat(BatteryBarView.filledPart(200, 25, isRtl = false)).isEqualTo(0f to 50f)
        assertThat(BatteryBarView.filledPart(200, 25, isRtl = true)).isEqualTo(150f to 200f)
    }
}
