/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.utils

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingValuesTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun jsonKeepsValuesAndWhatIsNotSet() {
        val values = mapOf(CLOCK to "93", WIDGETS to null)

        val json = JSONObject(SettingValues.toJson(values).toString())

        assertThat(SettingValues.fromJson(json, values.keys)).isEqualTo(values)
    }

    @Test
    fun jsonOnlyGivesAllowedSettings() {
        val json = SettingValues.toJson(mapOf(CLOCK to "93", SettingKey.secure("other") to "1"))

        assertThat(SettingValues.fromJson(json, setOf(CLOCK))).containsExactly(CLOCK, "93")
    }

    @Test
    fun aBackupOfTheFirstVersionIsRead() {
        val backup = """
            {"format": "aeonlab_settings_backup", "version": 1, "created_at": 5, "device": "x",
             "settings": {
                "system": {"lockscreen_widgets_enabled": "1", "not_ours": "1"},
                "secure": {"lock_screen_custom_clock_style": "93", "depth_wallpaper_enabled": null}
             }}
        """

        val result = AeonLabBackupManager.parse(context, backup.toByteArray())

        val parsed = (result as AeonLabBackupManager.ParseResult.Success).backup
        assertThat(parsed.entries).containsExactly(WIDGETS, "1", CLOCK, "93")
        assertThat(parsed.totalCount).isEqualTo(2)
    }

    @Test
    fun picturesAreNotKnown() {
        assertThat(KnownSettings.all(context).map { it.name })
            .doesNotContain("depth_wallpaper_subject_image_uri")
    }

    private companion object {
        val CLOCK = SettingKey.secure("lock_screen_custom_clock_style")
        val WIDGETS = SettingKey.system("lockscreen_widgets_enabled")
    }
}
