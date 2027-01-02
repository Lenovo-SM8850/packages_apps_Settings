/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.fragments.lockscreen.editor

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.synkaeon.settings.fragments.lockscreen.editor.EditorOptions.DEPTH_ENABLED
import org.synkaeon.settings.fragments.lockscreen.editor.EditorOptions.FRAME
import org.synkaeon.settings.fragments.lockscreen.editor.EditorOptions.GLASS_HOME
import org.synkaeon.settings.fragments.lockscreen.editor.EditorOptions.GLASS_LOCK
import org.synkaeon.settings.utils.SettingKey

/** Glass and a frame exclude the depth wallpaper. */
@RunWith(AndroidJUnit4::class)
class LookRulesTest {
    private val stored = mutableMapOf<SettingKey, String?>()

    private fun settle(vararg changes: Pair<SettingKey, String?>, last: SettingKey? = null) =
        LookRules.settle(mapOf(*changes), last, stored::get)

    @Test
    fun withoutDepth_everythingStays() {
        val changes = mapOf<SettingKey, String?>(GLASS_LOCK to "1", FRAME to "2")
        assertThat(LookRules.settle(changes, GLASS_LOCK, stored::get)).isEqualTo(changes)
    }

    @Test
    fun glass_turnsDepthOff() {
        stored[DEPTH_ENABLED] = "1"
        assertThat(settle(GLASS_LOCK to "1", last = GLASS_LOCK))
            .containsExactly(GLASS_LOCK, "1", DEPTH_ENABLED, "0")
    }

    @Test
    fun depth_turnsGlassAndFrameOff() {
        stored[GLASS_LOCK] = "3"
        stored[FRAME] = "1"
        assertThat(settle(DEPTH_ENABLED to "1", last = DEPTH_ENABLED))
            .containsExactly(DEPTH_ENABLED, "1", GLASS_LOCK, "0", FRAME, "0")
    }

    @Test
    fun glassAfterDepthInOneDraft_wins() {
        assertThat(settle(DEPTH_ENABLED to "1", GLASS_LOCK to "2", last = GLASS_LOCK))
            .containsExactly(DEPTH_ENABLED, "0", GLASS_LOCK, "2")
    }

    @Test
    fun glassOfTheHomeScreen_staysWithDepth() {
        stored[DEPTH_ENABLED] = "1"
        assertThat(settle(GLASS_HOME to "1", last = GLASS_HOME)).containsExactly(GLASS_HOME, "1")
    }

    @Test
    fun oldLookWithDepth_takesTheStoredGlassOff() {
        stored[GLASS_LOCK] = "1"
        assertThat(settle(DEPTH_ENABLED to "1"))
            .containsExactly(DEPTH_ENABLED, "1", GLASS_LOCK, "0")
    }
}
