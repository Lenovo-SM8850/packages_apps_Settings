/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.utils

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.settingslib.look.SettingsLook
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SystemStyleTest {
    private val store = FakeSettingStore()
    private val styles = SystemStyles(store)
    private val ticked = StylePart.entries.filter { it.isTicked }.toSet()

    @Test
    fun table_everyStyleWritesEverySettingOfTheTickedParts() {
        for (style in SystemStyle.entries - SystemStyle.STOCK) {
            for (part in ticked) {
                assertThat(part.valuesFor(style).keys).isEqualTo(part.keys)
            }
        }
    }

    @Test
    fun table_noSettingIsInTwoParts() {
        val keys = StylePart.entries.flatMap { it.keys }
        assertThat(keys).containsNoDuplicates()
    }

    @Test
    fun table_stockWritesNothing() {
        StylePart.entries.forEach { assertThat(it.valuesFor(SystemStyle.STOCK)).isEmpty() }
    }

    @Test
    fun table_quickSettingsHaveTheNumberOfTheStyle() {
        for (style in SystemStyle.entries - SystemStyle.STOCK) {
            assertThat(StylePart.QUICK_SETTINGS.valuesFor(style).values)
                .containsExactly(style.value.toString())
        }
    }

    @Test
    fun table_volumePanel() {
        assertThat(StylePart.VOLUME.valuesFor(SystemStyle.COLOR_OS))
            .containsExactly(VOLUME, "4", COS_VOLUME, "1")
        assertThat(StylePart.VOLUME.valuesFor(SystemStyle.ONE_UI))
            .containsExactly(VOLUME, "2", COS_VOLUME, "0")
        assertThat(StylePart.VOLUME.valuesFor(SystemStyle.HYPER_OS))
            .containsExactly(VOLUME, "8", COS_VOLUME, "0")
    }

    @Test
    fun table_pileIsOnlyInColorOsAndNotTicked() {
        assertThat(StylePart.NOTIFICATION_PILE.isTicked).isFalse()
        assertThat(SystemStyle.entries.filter(StylePart.NOTIFICATION_PILE::supports))
            .containsExactly(SystemStyle.COLOR_OS)
    }

    @Test
    fun apply_writesTheStyleLast() {
        styles.apply(SystemStyle.HYPER_OS, ticked)

        assertThat(styles.current).isEqualTo(SystemStyle.HYPER_OS)
        assertThat(store.values[STYLE]).isEqualTo("8")
        assertThat(store.writes.take(2)).containsExactly(UNDO, BACKUP).inOrder()
        assertThat(store.writes.takeLast(2)).containsExactly(STYLE, UNDO).inOrder()
    }

    @Test
    fun apply_writesNoNewPart() {
        styles.apply(SystemStyle.ONE_UI, ticked)

        assertThat(store.writes).containsNoneIn(NewStylePart.entries.map { it.key })
    }

    @Test
    fun apply_turnsColorOsPartsOffWhileAllAreOn() {
        store.values[ALL_COLOR_OS] = "1"

        styles.apply(SystemStyle.ONE_UI, ticked)

        assertThat(store.values[COS_MEDIA]).isEqualTo("0")
        assertThat(store.values[COS_VOLUME]).isEqualTo("0")
        assertThat(store.values[ALL_COLOR_OS]).isEqualTo("1")
    }

    @Test
    fun settingsLook_hasTheValuesOfTheStyles() {
        assertThat(NewStylePart.SETTINGS_LOOK.setting).isEqualTo(SettingsLook.SETTING)
        assertThat(NewStylePart.DIALOGS.setting).isEqualTo(SettingsLook.SETTING_DIALOGS)
        assertThat(SettingsLook.entries.map { it.value })
            .containsExactlyElementsIn(SystemStyle.entries.map { it.value })
    }

    @Test
    fun stock_givesBackSetAndUnsetSettings() {
        store.values[PANEL] = "3"
        store.values[COS_MEDIA] = "0"
        store.values[VOLUME] = ""
        val before = store.values.toMap()

        styles.apply(SystemStyle.COLOR_OS, StylePart.entries.toSet())
        assertThat(store.values).isNotEqualTo(before)
        styles.apply(SystemStyle.STOCK, ticked)

        assertThat(withoutUndo()).isEqualTo(before)
    }

    @Test
    fun stock_withoutAStyleChangesNothing() {
        store.values[PANEL] = "2"
        val before = store.values.toMap()

        styles.apply(SystemStyle.STOCK, ticked)

        assertThat(store.values).isEqualTo(before)
    }

    @Test
    fun stock_afterSeveralStylesGivesBackTheFirstState() {
        store.values[PANEL] = "3"
        val before = store.values.toMap()

        styles.apply(SystemStyle.COLOR_OS, StylePart.entries.toSet())
        styles.apply(SystemStyle.HYPER_OS, ticked)
        styles.apply(SystemStyle.ONE_UI, ticked)
        styles.apply(SystemStyle.STOCK, ticked)

        assertThat(withoutUndo()).isEqualTo(before)
    }

    @Test
    fun apply_givesBackAPartThatTheNextStyleDoesNotHave() {
        styles.apply(SystemStyle.COLOR_OS, StylePart.entries.toSet())
        assertThat(store.values[PILE]).isEqualTo("1")

        styles.apply(SystemStyle.HYPER_OS, StylePart.entries.toSet())

        assertThat(store.values).doesNotContainKey(PILE)
    }

    @Test
    fun stock_keepsWhatWasChangedByHand() {
        store.values[PANEL] = "3"
        styles.apply(SystemStyle.HYPER_OS, ticked)
        store.values[PANEL] = "4"
        assertThat(styles.stateOf(StylePart.QUICK_SETTINGS)).isEqualTo(PartState.CHANGED_BY_HAND)
        assertThat(styles.stateOf(StylePart.CHARGING)).isEqualTo(PartState.APPLIED)

        styles.apply(SystemStyle.STOCK, ticked)

        assertThat(withoutUndo()).containsExactly(PANEL, "4")
    }

    @Test
    fun apply_leavesOutWhatIsNotTicked() {
        store.values[PANEL] = "3"

        styles.apply(SystemStyle.HYPER_OS, ticked - StylePart.QUICK_SETTINGS)

        assertThat(store.values[PANEL]).isEqualTo("3")
        assertThat(styles.stateOf(StylePart.QUICK_SETTINGS)).isEqualTo(PartState.LEFT_OUT)
    }

    @Test
    fun apply_partLeftOutLaterGetsItsOldValueBack() {
        store.values[PANEL] = "3"
        styles.apply(SystemStyle.HYPER_OS, ticked)

        styles.apply(SystemStyle.HYPER_OS, ticked - StylePart.QUICK_SETTINGS)
        assertThat(store.values[PANEL]).isEqualTo("3")

        // Changed while it was left out, so this is what it has to get back.
        store.values[PANEL] = "5"
        styles.apply(SystemStyle.HYPER_OS, ticked)
        assertThat(store.values[PANEL]).isEqualTo("8")
        styles.apply(SystemStyle.STOCK, ticked)
        assertThat(withoutUndo()).containsExactly(PANEL, "5")
    }

    @Test
    fun backup_ignoresWhatIsNotInTheTable() {
        store.values[BACKUP] =
            """{"parts":["QUICK_SETTINGS","OTHER"],"values":{"secure:adb_enabled":"1"}}"""
        store.values[STYLE] = "8"
        store.values[PANEL] = "8"

        styles.apply(SystemStyle.STOCK, ticked)

        assertThat(withoutUndo()).isEmpty()
    }

    @Test
    fun backup_thatCannotBeReadIsNoCrash() {
        store.values[BACKUP] = "no json"
        store.values[STYLE] = "8"

        styles.apply(SystemStyle.STOCK, ticked)

        assertThat(withoutUndo()).isEmpty()
    }

    @Test
    fun undo_bringsBackTheStyleBefore() {
        store.values[PANEL] = "3"
        styles.apply(SystemStyle.COLOR_OS, StylePart.entries.toSet())
        val before = withoutUndo()

        styles.apply(SystemStyle.HYPER_OS, ticked)
        assertThat(styles.canUndo).isTrue()
        styles.undo()

        assertThat(store.values).isEqualTo(before)
        assertThat(styles.current).isEqualTo(SystemStyle.COLOR_OS)
        assertThat(styles.canUndo).isFalse()
    }

    @Test
    fun undo_ofTheFirstStyleBringsBackSetAndUnsetSettings() {
        store.values[PANEL] = "3"
        store.values[VOLUME] = ""
        val before = store.values.toMap()

        styles.apply(SystemStyle.ONE_UI, ticked)
        styles.undo()

        assertThat(store.values).isEqualTo(before)
    }

    @Test
    fun undo_ofStockBringsTheStyleBack() {
        styles.apply(SystemStyle.ONE_UI, ticked)
        val before = withoutUndo()

        styles.apply(SystemStyle.STOCK, ticked)
        styles.undo()

        assertThat(store.values).isEqualTo(before)
        assertThat(styles.stateOf(StylePart.VOLUME)).isEqualTo(PartState.APPLIED)
    }

    @Test
    fun undo_bringsBackWhatWasChangedByHandBeforeTheStyle() {
        styles.apply(SystemStyle.HYPER_OS, ticked)
        store.values[PANEL] = "4"

        styles.apply(SystemStyle.ONE_UI, ticked)
        styles.undo()

        assertThat(store.values[PANEL]).isEqualTo("4")
        assertThat(styles.current).isEqualTo(SystemStyle.HYPER_OS)
    }

    @Test
    fun undo_keepsPartsThatTheChangeDidNotTouch() {
        styles.apply(SystemStyle.HYPER_OS, ticked - StylePart.VOLUME)
        store.values[VOLUME] = "3"

        styles.undo()

        assertThat(store.values).containsExactly(VOLUME, "3")
    }

    @Test
    fun undo_isNotLostIfTheSameStyleIsPickedAgain() {
        store.values[PANEL] = "3"
        val before = store.values.toMap()

        styles.apply(SystemStyle.HYPER_OS, ticked)
        styles.apply(SystemStyle.HYPER_OS, ticked)
        styles.undo()

        assertThat(store.values).isEqualTo(before)
    }

    @Test
    fun undo_withoutAChangeDoesNothing() {
        store.values[PANEL] = "3"
        styles.apply(SystemStyle.STOCK, ticked)
        assertThat(styles.canUndo).isFalse()

        styles.undo()

        assertThat(store.values).containsExactly(PANEL, "3")
    }

    @Test
    fun undo_ignoresWhatIsNotInTheTable() {
        store.values[UNDO] = """{"secure":{"adb_enabled":"1","system_style":"7"}}"""

        styles.undo()

        assertThat(store.values).containsExactly(STYLE, "7")
    }

    @Test
    fun undo_thatCannotBeReadIsNoCrash() {
        store.values[UNDO] = "no json"

        assertThat(styles.canUndo).isFalse()
        styles.undo()

        assertThat(store.values).isEmpty()
    }

    @Test
    fun isMixed_onlyIfAPartHasAnotherLook() {
        assertThat(styles.isMixed).isFalse()
        styles.apply(SystemStyle.HYPER_OS, ticked)
        assertThat(styles.isMixed).isFalse()

        store.values[NewStylePart.DIALOGS.key] = "8"
        assertThat(styles.isMixed).isFalse()
        store.values[NewStylePart.DIALOGS.key] = "7"
        assertThat(styles.isMixed).isTrue()
        store.values[NewStylePart.DIALOGS.key] = "-1"

        store.values[PANEL] = "4"
        assertThat(styles.isMixed).isTrue()
    }

    @Test
    fun isMixed_withoutAStyle() {
        store.values[PANEL] = "0"
        assertThat(styles.isMixed).isFalse()

        store.values[PANEL] = "7"
        assertThat(styles.isMixed).isTrue()
    }

    @Test
    fun chosenParts_areThoseWithTheStyle() {
        assertThat(styles.chosenParts).isEqualTo(ticked)

        styles.apply(SystemStyle.HYPER_OS, ticked - StylePart.CHARGING)

        assertThat(styles.chosenParts).isEqualTo(ticked - StylePart.CHARGING)
    }

    private fun withoutUndo() = store.values - UNDO

    private companion object {
        val STYLE = SettingKey.secure("system_style")
        val BACKUP = SettingKey.secure("system_style_backup")
        val UNDO = SettingKey.secure("system_style_undo")
        val PANEL = SettingKey.system("qs_panel_style")
        val VOLUME = SettingKey.secure("volume_panel_style")
        val COS_VOLUME = SettingKey.secure("cos_volume")
        val COS_MEDIA = SettingKey.secure("cos_media")
        val ALL_COLOR_OS = SettingKey.secure("cos_experience")
        val PILE = SettingKey.secure("cos_notification_pile")
    }
}
