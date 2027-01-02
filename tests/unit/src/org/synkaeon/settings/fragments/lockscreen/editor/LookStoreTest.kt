/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.fragments.lockscreen.editor

import android.graphics.Rect
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.io.IOException
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LookStoreTest {
    @get:Rule val folder = TemporaryFolder()

    private val root by lazy { File(folder.root, "looks") }
    private val store by lazy {
        LookStore(root, setOf(EditorOptions.CLOCK_STYLE, EditorOptions.CLOCK_FACE))
    }
    private lateinit var image: File
    private lateinit var subject: File

    @Before
    fun setUp() {
        image = folder.newFile("image").apply { writeText("wallpaper") }
        subject = folder.newFile("subject.PNG").apply { writeText("subject") }
    }

    private fun look(kind: Look.Kind = Look.Kind.SAVED, createdAt: Long = 1) = Look(
        id = "",
        kind = kind,
        name = "My look",
        createdAt = createdAt,
        values = mapOf(EditorOptions.CLOCK_STYLE to "93", EditorOptions.CLOCK_FACE to null),
        font = "android",
        wallpaper = LookWallpaper(
            image = image,
            crops = mapOf(0 to Rect(1, 2, 3, 4)),
            sourceId = 7,
            isShared = true,
        ),
        pictures = mapOf(LookPicture.SUBJECT to subject, LookPicture.AOD_IMAGE to null),
    )

    @Test
    fun aSavedLookIsReadAsItWas() {
        val saved = store.save(look())

        val read = store.list().single()

        assertThat(read).isEqualTo(saved)
        assertThat(read.values).isEqualTo(look().values)
        assertThat(read.wallpaper!!.crops).isEqualTo(look().wallpaper!!.crops)
        assertThat(read.wallpaper!!.sourceId).isEqualTo(7)
        assertThat(read.pictures).containsEntry(LookPicture.AOD_IMAGE, null)
    }

    @Test
    fun aLookHasItsOwnFiles() {
        store.save(look())
        image.delete()
        subject.delete()

        val read = store.list().single()

        assertThat(read.wallpaper!!.image!!.readText()).isEqualTo("wallpaper")
        assertThat(read.pictures[LookPicture.SUBJECT]!!.readText()).isEqualTo("subject")
        assertThat(read.pictures[LookPicture.SUBJECT]!!.extension).isEqualTo("png")
    }

    @Test
    fun aLiveWallpaperIsKept() {
        val live = LiveWallpaper("a.b/a.b.C", "id", "content")

        store.save(look().copy(wallpaper = LookWallpaper(live = live)))

        assertThat(store.list().single().wallpaper).isEqualTo(LookWallpaper(live = live))
    }

    @Test
    fun beforeComesFirstAndThenTheNewest() {
        store.save(look(createdAt = 2))
        store.save(look(Look.Kind.BEFORE, createdAt = 1))
        store.save(look(createdAt = 3))

        assertThat(store.list().map { it.createdAt }).containsExactly(1L, 3L, 2L).inOrder()
    }

    @Test
    fun aLookWithAMissingFileIsNotKept() {
        image.delete()

        assertThrows(IOException::class.java) { store.save(look()) }

        assertThat(store.list()).isEmpty()
        assertThat(root.list()).isEmpty()
    }

    @Test
    fun brokenAndUnfinishedLooksAreLeftOut() {
        File(root, "broken").mkdirs()
        File(root, "broken/look.json").writeText("{")
        File(root, ".new-1").mkdirs()

        assertThat(store.list()).isEmpty()

        store.cleanUp()

        assertThat(root.list()).asList().containsExactly("broken")
    }

    @Test
    fun renameAndDelete() {
        val saved = store.save(look())

        assertThat(store.rename(saved.id, "Other")).isTrue()
        assertThat(store.list().single()).isEqualTo(saved.copy(name = "Other"))

        store.delete(saved.id)
        assertThat(store.list()).isEmpty()
    }
}
