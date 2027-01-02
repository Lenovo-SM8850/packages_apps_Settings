/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.look

import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.settingslib.look.SettingsLook
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FirstPageTest {

    private val looks = SettingsLook.entries.filter { it != SettingsLook.STOCK }

    @Test
    fun cardsOf_stock_hasNone() {
        assertThat(FirstPage.cardsOf(SettingsLook.STOCK)).isEmpty()
    }

    @Test
    fun cardsOf_eachLook_hasTheSameRowsOnce() {
        val rows = looks.map { look -> FirstPage.cardsOf(look).flatMap { it.second } }

        for (row in rows) {
            assertThat(row).containsNoDuplicates()
            assertThat(row).containsExactlyElementsIn(rows.first())
        }
    }

    @Test
    fun iconColor_ofOurRow_isThatOfTheSystem() {
        assertThat(FirstPage.iconColor(SettingsLook.HYPER_OS, "top_level_sound", Color.GREEN))
            .isEqualTo(0xFFE64B3B.toInt())
        assertThat(FirstPage.iconColor(SettingsLook.ONE_UI, "top_level_battery", Color.RED))
            .isEqualTo(0xFF65C23B.toInt())
    }

    @Test
    fun iconColor_ofAnotherApp_isTheClosestOfTheSystem() {
        assertThat(FirstPage.iconColor(SettingsLook.HYPER_OS, "an.app", 0xFFFFD0CC.toInt()))
            .isEqualTo(0xFFE64B3B.toInt())
    }

    @Test
    fun isAlwaysDescribed_onlyForRowsWithoutAState() {
        assertThat(FirstPage.isAlwaysDescribed("top_level_network")).isTrue()
        assertThat(FirstPage.isAlwaysDescribed("top_level_aeonlab")).isTrue()
        for (key in listOf("home_row_wifi", "top_level_battery", "top_level_storage", null)) {
            assertThat(FirstPage.isAlwaysDescribed(key)).isFalse()
        }
    }
}
