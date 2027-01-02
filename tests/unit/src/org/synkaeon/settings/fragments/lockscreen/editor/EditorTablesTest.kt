/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.fragments.lockscreen.editor

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import org.junit.runner.RunWith
import org.synkaeon.settings.fragments.lockscreen.ClockUtils

/** The tables of the editor: its options, templates, groups of clocks and places for widgets. */
@RunWith(AndroidJUnit4::class)
class EditorTablesTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun aLookHoldsEveryOptionOfTheEditor() {
        val keys = LookPart.allKeys(context)
        val options =
            EditorOptions.CLOCK + EditorOptions.WIDGETS + EditorOptions.SHORTCUTS +
                EditorOptions.DEPTH + EditorOptions.NOTIFICATIONS + EditorOptions.AOD

        assertThat(keys).containsAtLeastElementsIn(options.map { it.key })
    }

    @Test
    fun theDefaultTemplateTakesEverythingBack() {
        val look = LookTemplate.DEFAULT.toLook(context)

        assertThat(look.values.keys).isEqualTo(LookPart.allKeys(context))
        assertThat(look.values.values.toSet()).containsExactly(null)
        assertThat(look.wallpaper).isNull()
    }

    @Test
    fun templatesHaveClocksThatExist() {
        for (template in LookTemplate.entries) {
            val look = template.toLook(context)
            val clock = look.values[EditorOptions.CLOCK_STYLE]?.toInt() ?: 0
            assertWithMessage(template.name).that(ClockUtils.indexOfClock(clock)).isAtLeast(0)
            assertWithMessage(template.name).that(LookPart.allKeys(context))
                .containsAtLeastElementsIn(look.values.keys)
        }
    }

    @Test
    fun everyClockIsInOneGroup() {
        val clocks = ClockGroup.entries.flatMap { it.clocks }

        assertThat(clocks).containsExactlyElementsIn(ClockUtils.CLOCKS)
    }

    @Test
    fun aWidgetOnlyChangesItsOwnPlace() {
        assertThat(WidgetSlot.SMALL_3.write(null, "wifi")).isEqualTo("none,none,wifi,none")
        assertThat(WidgetSlot.SMALL_1.write("bt,torch", "wifi")).isEqualTo("wifi,torch,none,none")
        assertThat(WidgetSlot.BIG_2.read("media, weather")).isEqualTo("weather")
        assertThat(WidgetSlot.BIG_2.read("media")).isEqualTo("none")
    }
}
