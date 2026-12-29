/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.firmwareversion

import android.content.Context
import android.os.Build
import android.os.SystemProperties
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.preference.Preference
import com.android.settings.R
import com.android.settingslib.metadata.PreferenceMetadata
import com.android.settingslib.metadata.UI_ONLY_PREFERENCE
import com.android.settingslib.preference.PreferenceBinding
import com.android.settingslib.spa.framework.theme.SettingsTheme
import com.android.settingslib.widget.LayoutPreference

/**
 * The top of the Android version screen: Synkaeon logo, Android version and, on official builds, a
 * tag. [FirmwareVersionHeader] draws the color behind it.
 */
class FirmwareVersionHeroPreference : PreferenceMetadata, PreferenceBinding {

    override val key: String
        get() = "firmware_version_hero"

    override val purpose: Int
        get() = R.string.synkaeon_logo_purpose

    override val indexable
        get() = false

    override fun tags(context: Context) = arrayOf(UI_ONLY_PREFERENCE)

    override fun createWidget(context: Context): Preference =
        composePreference(context, R.id.firmware_version_hero) { FirmwareVersionHero() }
}

/** A row that shows [content]. It is not a list item, so it brings its own touch targets. */
internal fun composePreference(
    context: Context,
    viewId: Int,
    content: @Composable () -> Unit,
): Preference {
    val view = ComposeView(context)
    view.id = viewId
    view.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
    view.setContent { SettingsTheme { content() } }
    return LayoutPreference(context, view).apply { isSelectable = false }
}

@Composable
private fun FirmwareVersionHero() {
    // The same in the light and the dark theme, like the header behind it
    val color = colorResource(android.R.color.system_primary_fixed_dim)
    val onColor = colorResource(android.R.color.system_on_primary_fixed)
    Column(
        modifier =
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Wordmark()
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Android " + Build.VERSION.RELEASE_OR_PREVIEW_DISPLAY,
                style = MaterialTheme.typography.titleMedium,
                color = onColor,
            )
            if (SystemProperties.get("ro.synkaeon.build.type").equals("Official", true)) {
                Surface(shape = CircleShape, color = onColor, contentColor = color) {
                    Row(
                        modifier =
                            Modifier.padding(start = 10.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_firmware_version_official),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.firmware_version_official),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Wordmark() {
    val synk = colorResource(android.R.color.system_on_primary_fixed)
    val aeon = colorResource(android.R.color.system_on_primary_fixed_variant).copy(alpha = 0.85f)
    val label = stringResource(R.string.firmware_version_logo)
    Canvas(
        Modifier.widthIn(max = 360.dp)
            .fillMaxWidth(0.9f)
            .aspectRatio(SynkaeonWordmark.WIDTH / SynkaeonWordmark.HEIGHT)
            .semantics { contentDescription = label }
    ) {
        val scale = size.width / SynkaeonWordmark.WIDTH
        withTransform({
            scale(scale, scale, Offset.Zero)
            translate(-SynkaeonWordmark.LEFT, -SynkaeonWordmark.TOP)
        }) {
            drawPath(SynkaeonWordmark.synk.asComposePath(), synk)
            drawPath(SynkaeonWordmark.aeon.asComposePath(), aeon)
        }
    }
}
