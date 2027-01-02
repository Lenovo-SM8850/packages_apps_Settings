/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.fragments

import android.content.Context
import android.content.res.XmlResourceParser
import android.os.Bundle
import androidx.annotation.XmlRes
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.settings.R
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PageSectionTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun everyGroupIsOnItsPage() {
        for (section in PageSection.entries) {
            assertWithMessage(section.name).that(groupsOf(section.page))
                .containsAtLeastElementsIn(section.groups)
        }
    }

    /** These pages have no link that shows all of them, so a group without a section is lost. */
    @Test
    fun everyGroupOfASplitPageIsInOneSection() {
        for (page in listOf(
            R.xml.synkaeon_settings_themes, R.xml.synkaeon_settings_miscellaneous,
        )) {
            val groups =
                PageSection.entries.filter { it.page == page }.flatMap { it.groups.toList() }
            // Spoofing hub has a link of its own.
            assertThat(groups).containsExactlyElementsIn(groupsOf(page) - SPOOFING)
        }
    }

    @Test
    fun theStartPageLinksEverySection() {
        val linked = mutableListOf<String>()
        context.resources.getXml(R.xml.synkaeon_settings).use { parser ->
            while (parser.next() != XmlResourceParser.END_DOCUMENT) {
                if (parser.eventType != XmlResourceParser.START_TAG) continue
                if (parser.name == "extra") linked += parser.attribute("value")!!
            }
        }

        assertThat(linked).containsExactlyElementsIn(PageSection.entries.map { it.id })
    }

    @Test
    fun of_isNullForAWholePage() {
        assertThat(PageSection.of(null)).isNull()
        assertThat(PageSection.of(Bundle())).isNull()
        assertThat(PageSection.of(Bundle().apply {
            putString(PageSection.ARGUMENT, "live")
        })).isEqualTo(PageSection.LIVE_ACTIVITIES)
    }

    private fun groupsOf(@XmlRes page: Int): List<String> {
        val groups = mutableListOf<String>()
        context.resources.getXml(page).use { parser ->
            while (parser.next() != XmlResourceParser.END_DOCUMENT) {
                if (parser.eventType != XmlResourceParser.START_TAG || parser.depth != 2) continue
                if (parser.name.endsWith("PreferenceCategory")) {
                    parser.attribute("key")?.let { groups += it }
                }
            }
        }
        return groups
    }

    private fun XmlResourceParser.attribute(name: String): String? =
        getAttributeValue("http://schemas.android.com/apk/res/android", name)

    private companion object {
        const val SPOOFING = "miscellaneous_spoofing_category"
    }
}
