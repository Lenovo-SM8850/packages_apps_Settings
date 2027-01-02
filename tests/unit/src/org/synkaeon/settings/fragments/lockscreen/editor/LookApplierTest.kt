/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.fragments.lockscreen.editor

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.synkaeon.settings.utils.SettingKey
import org.synkaeon.settings.utils.SettingStore

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class LookApplierTest {
    private val steps = mutableListOf<String>()
    private val values = mutableMapOf<SettingKey, String?>()

    private val store =
        object : SettingStore {
            override fun get(key: SettingKey) = values[key]

            override fun put(key: SettingKey, value: String?): Boolean {
                steps += "${key.name}=$value"
                values[key] = value
                return true
            }
        }

    private inner class FakeDevice(
        private val canSet: Boolean = true,
        private val changesId: Boolean = true,
        private val isShown: Boolean = false,
    ) : LookDevice {
        private var id = 1
        private var asked = 0

        // The new ID takes a moment
        override fun wallpaperId() =
            if (changesId && "wallpaper" in steps && ++asked > 2) 2.also { id = it } else id

        override fun shows(wallpaper: LookWallpaper) = isShown

        override fun setWallpaper(wallpaper: LookWallpaper): Boolean {
            steps += "wallpaper"
            return canSet
        }

        override fun font() = "android"

        override fun setFont(font: String) {
            steps += "font"
        }

        override fun install(picture: LookPicture, file: File): String {
            steps += "copy at wallpaper $id"
            return "/copy"
        }

        override fun removeOthers(picture: LookPicture, path: String) {
            steps += "clean"
        }
    }

    private val look = Look(
        id = "",
        kind = Look.Kind.SAVED,
        name = "",
        createdAt = 0,
        values = linkedMapOf(
            EditorOptions.CLOCK_STYLE to "93",
            EditorOptions.CLOCK_FACE to "{}",
            EditorOptions.SHORTCUT_STYLE to null,
            EditorOptions.DEPTH_ENABLED to "1",
        ),
        font = "font",
        wallpaper = LookWallpaper(image = File("/image")),
        pictures = mapOf(LookPicture.SUBJECT to File("/subject")),
    )

    @Test
    fun wallpaperSubjectSettingsAndTheClockLast() = runTest {
        val result = LookApplier(store, FakeDevice()).apply(look)

        assertThat(result).isEqualTo(LookApplier.Result.DONE)
        assertThat(steps)
            .containsExactly(
                "wallpaper",
                "copy at wallpaper 2",
                "depth_wallpaper_subject_image_uri=/copy",
                "clean",
                "font",
                "depth_wallpaper_enabled=1",
                "lock_screen_custom_clock_style=93",
            )
            .inOrder()
    }

    @Test
    fun withoutTheWallpaperNothingElseChanges() = runTest {
        val result = LookApplier(store, FakeDevice(canSet = false)).apply(look)

        assertThat(result).isEqualTo(LookApplier.Result.NO_WALLPAPER)
        assertThat(steps).containsExactly("wallpaper")
    }

    @Test
    fun aWallpaperThatNeverArrivesIsAFailure() = runTest {
        val result = LookApplier(store, FakeDevice(changesId = false)).apply(look)

        assertThat(result).isEqualTo(LookApplier.Result.NO_WALLPAPER)
        assertThat(values).isEmpty()
    }

    @Test
    fun theSameWallpaperIsNotSetAgain() = runTest {
        LookApplier(store, FakeDevice(isShown = true)).apply(look)

        assertThat(steps).doesNotContain("wallpaper")
        assertThat(steps).contains("copy at wallpaper 1")
    }

    @Test
    fun whatIsTheSameIsNotWritten() = runTest {
        values[EditorOptions.CLOCK_STYLE] = "93"
        values[EditorOptions.SHORTCUT_STYLE] = "1"
        val settingsOnly = look.copy(font = null, wallpaper = null, pictures = emptyMap())

        LookApplier(store, FakeDevice()).apply(settingsOnly)

        assertThat(steps)
            .containsExactly("lockscreen_shortcut_style=null", "depth_wallpaper_enabled=1")
            .inOrder()
    }

    @Test
    fun aClockOfGoogleComesWithoutOurs() {
        val face = EditorOptions.CLOCK_FACE to "{\"clockId\":\"DIGITAL_CLOCK_FLEX\"}"

        assertThat(LookApplier.inOrder(mapOf(EditorOptions.CLOCK_STYLE to "0", face)))
            .containsExactly(face, EditorOptions.CLOCK_STYLE to "0")
            .inOrder()
        assertThat(LookApplier.inOrder(mapOf(EditorOptions.CLOCK_STYLE to "93", face)))
            .containsExactly(EditorOptions.CLOCK_STYLE to "93")
    }
}
