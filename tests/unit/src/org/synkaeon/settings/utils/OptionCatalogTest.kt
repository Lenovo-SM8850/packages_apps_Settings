/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.utils

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OptionCatalogTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val store = FakeSettingStore()
    private val catalog = OptionCatalog(context, store)

    @Test
    fun everyPageHasOptions() {
        OptionPage.entries.forEach {
            assertWithMessage(it.name).that(catalog.optionsOf(it)).isNotEmpty()
        }
    }

    @Test
    fun nothingIsChangedWithoutValues() {
        assertThat(catalog.changed()).isEmpty()
    }

    @Test
    fun nothingIsChangedByStoredDefaults() {
        for (option in OptionPage.entries.flatMap(catalog::optionsOf)) {
            option.default?.let { store.values[option.key] = it }
        }

        assertThat(catalog.changed().map { it.option.key }).isEmpty()
    }

    @Test
    fun aChangedOptionOfTwoPagesIsListedOnceOnItsOwnPage() {
        store.values[EDGE_LIGHT] = "1"

        val changed = catalog.changed().single()

        assertThat(changed.option.key).isEqualTo(EDGE_LIGHT)
        assertThat(changed.option.page).isEqualTo(OptionPage.EDGE_LIGHT)
        assertThat(catalog.changedOn(OptionPage.LOCK_SCREEN).single().option.key)
            .isEqualTo(EDGE_LIGHT)
    }

    @Test
    fun theNumberOfChangesCountsEachOptionOnce() {
        // On two pages, and a part of the style that is on two pages too.
        store.values[EDGE_LIGHT] = "1"
        store.values[SettingKey.secure("toast_style")] = "7"
        store.values[SettingKey.secure("dialog_style")] = "8"
        // The default, and what is no option.
        store.values[SettingKey.secure("power_menu_style")] = "-1"
        store.values[SettingKey.secure("system_style_undo")] = "{}"

        assertThat(catalog.changed()).hasSize(3)
    }

    @Test
    fun theNumberOfChangesIsNoneAfterAReset() {
        store.values[EDGE_LIGHT] = "1"
        store.values[SettingKey.secure("dialog_style")] = "8"

        catalog.reset(catalog.changed().map { it.option })

        assertThat(catalog.changed()).isEmpty()
    }

    @Test
    fun switchesCompareByMeaning() {
        val option = option(OptionKind.SWITCH, "true")

        assertThat(option.isChangedBy(null)).isFalse()
        assertThat(option.isChangedBy("1")).isFalse()
        assertThat(option.isChangedBy("0")).isTrue()
    }

    @Test
    fun colorsCompareByMeaning() {
        val option = option(OptionKind.COLOR, "0xFF2196F3")

        assertThat(option.isChangedBy("-14575885")).isFalse()
        assertThat(option.isChangedBy("-1")).isTrue()
    }

    @Test
    fun anEmptyTextIsTheSameAsNone() {
        val option = option(OptionKind.VALUE, null)

        assertThat(option.isChangedBy("")).isFalse()
        assertThat(option.isChangedBy("1")).isTrue()
    }

    @Test
    fun resetRemovesTheValue() {
        store.values[EDGE_LIGHT] = "1"

        catalog.reset(catalog.changed().map { it.option })

        assertThat(store.values).isEmpty()
    }

    @Test
    fun resetOfWhatTheSystemLoadsStoresTheDefault() {
        val headsUp = SettingKey(SettingTable.GLOBAL, "heads_up_notifications_enabled")
        store.values[headsUp] = "0"
        val option = Option(headsUp, "", OptionPage.NOTIFICATIONS, "1", OptionKind.SWITCH)

        catalog.reset(listOf(option))

        assertThat(store.values).containsExactly(headsUp, "1")
    }

    private fun option(kind: OptionKind, default: String?) =
        Option(SettingKey.system("test"), "", OptionPage.STATUS_BAR, default, kind)

    private companion object {
        val EDGE_LIGHT = SettingKey.system("edge_light_enabled")
    }
}
