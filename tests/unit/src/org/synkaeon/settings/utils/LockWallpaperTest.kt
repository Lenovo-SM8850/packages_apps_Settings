/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.utils

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.settingslib.wallpaper.WallpaperEffectKeys
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LockWallpaperTest {
    private val settings = mutableMapOf<SettingKey, String?>()

    private fun differ() = LockWallpaper.differ(settings::get)

    @Test
    fun screensThatLookTheSame_shareTheirWallpaper() {
        assertThat(differ()).isFalse()

        settings[SettingKey.secure(WallpaperEffectKeys.GLASS_LOCK)] = "1"
        settings[SettingKey.secure(WallpaperEffectKeys.GLASS_HOME)] = "1"
        assertThat(differ()).isFalse()
    }

    @Test
    fun glassOnOneScreen_needsTwoWallpapers() {
        settings[SettingKey.secure(WallpaperEffectKeys.GLASS_LOCK)] = "1"
        assertThat(differ()).isTrue()
    }

    @Test
    fun depth_keepsTheWallpaperThatItsSubjectIsFrom() {
        settings[SettingKey.system(WallpaperEffectKeys.DEPTH_ENABLED)] = "1"
        settings[SettingKey.secure(WallpaperEffectKeys.GLASS_HOME)] = "1"
        assertThat(differ()).isFalse()
    }

    @Test
    fun oldBackup_keepsTheEffects() {
        val backup = """{"format":"aeonlab_settings_backup","version":1,"settings":{"sysprop":{
            "persist.sys.wallpaper.effect_type":"8","persist.sys.wallpaper.effect_target":"2"}}}"""
        val result =
            AeonLabBackupManager.parse(
                ApplicationProvider.getApplicationContext(), backup.toByteArray())

        val entries = (result as AeonLabBackupManager.ParseResult.Success).backup.entries
        assertThat(entries)
            .containsExactly(SettingKey.secure(WallpaperEffectKeys.EFFECT_LOCK), "8")
    }

    @Test
    fun cover_countsOnlyTheDigits() {
        val clock = intArrayOf(255, 255, 255, 0, 0, 20)
        val subject = intArrayOf(255, 0, 0, 255, 255, 255)
        val part = SubjectCover.ofClock(clock, subject)

        assertThat(part).isWithin(.01f).of(1 / 3f)
        assertThat(SubjectCover.hidesClock(part)).isFalse()
        assertThat(SubjectCover.hidesClock(.5f)).isTrue()
        assertThat(SubjectCover.ofClock(IntArray(6), subject)).isEqualTo(0f)
    }
}
