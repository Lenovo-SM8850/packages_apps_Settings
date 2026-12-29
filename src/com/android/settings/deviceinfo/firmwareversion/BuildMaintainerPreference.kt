/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.firmwareversion

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.util.Log
import android.widget.ImageView
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.preference.Preference
import com.android.settings.R
import com.android.settings.deviceinfo.hardwareinfo.ModelPageController
import com.android.settingslib.metadata.PreferenceAvailabilityProvider
import com.android.settingslib.metadata.PreferenceMetadata
import com.android.settingslib.metadata.UI_ONLY_PREFERENCE
import com.android.settingslib.metadata.preferencesapi.Stability
import com.android.settingslib.preference.PreferenceBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.synkaeon.settings.fragments.about.GithubAvatarLoader
import org.synkaeon.settings.utils.OtaEntry
import org.synkaeon.settings.utils.UrlUtils

/**
 * Who maintains this build. The name comes from the build_maintainer_summary overlay, as on the
 * model page, the page that a tap opens from build_maintainer_url and the picture from the drawable
 * build_maintainer_image. Official builds use the name and the GitHub user in the OTA repository,
 * as the model page does, for what the overlay leaves out. Without a name the card is hidden,
 * without a link it is not clickable. Without a picture it shows the one of the GitHub profile,
 * else the initial.
 */
class BuildMaintainerPreference :
    PreferenceMetadata, PreferenceAvailabilityProvider, PreferenceBinding {

    override val key: String
        get() = "build_maintainer"

    override val purpose: Int
        get() = R.string.build_maintainer_purpose

    override val title: Int
        get() = R.string.build_maintainer

    override val indexable
        get() = false

    override fun tags(context: Context) = arrayOf(UI_ONLY_PREFERENCE)

    override val availabilityDescription = "The build must name its maintainer."

    override fun getAvailabilityStability() = Stability.STABLE_UNTIL_APK_UPDATE

    // The name of an official build may take the network, the card stays empty without it
    override fun isAvailable(context: Context) =
        context.maintainerName() != null || ModelPageController.isOfficialBuild()

    override fun createWidget(context: Context): Preference {
        val name = context.maintainerName()
        val url =
            context.getString(R.string.build_maintainer_url).trim().takeIf {
                UrlUtils.isValidHttpUrl(it)
            }
        return composePreference(context, R.id.build_maintainer) {
            MaintainerCard(name, url, onOpen = { context.openLink(it) })
        }
    }

    private fun Context.maintainerName(): String? =
        getString(R.string.build_maintainer_summary).trim().takeUnless {
            it.isEmpty() || it.equals("Unknown", ignoreCase = true)
        }

    private fun Context.openLink(url: String) {
        try {
            startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No activity for the maintainer link", e)
        }
    }

    private companion object {
        const val TAG = "BuildMaintainer"
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MaintainerCard(overlayName: String?, overlayUrl: String?, onOpen: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val overlayUser = githubUser(overlayUrl)
    val otaData by
        produceState<OtaEntry?>(null) {
            if (overlayName == null || overlayUser == null) {
                value =
                    withContext(Dispatchers.IO) { ModelPageController.findOfficialOtaData(context) }
            }
        }
    val name = overlayName ?: otaData?.maintainer?.ifEmpty { null } ?: return
    val user = overlayUser ?: otaData?.github?.ifEmpty { null }
    val url = overlayUrl ?: UrlUtils.buildGithubUrl(user)
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val radius by
        animateDpAsState(
            if (pressed) 12.dp else CARD_RADIUS,
            MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "corners",
        )
    val modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp)
    val shape = RoundedCornerShape(radius.coerceAtLeast(0.dp))
    val content = @Composable { MaintainerRow(name, user, hasLink = url != null) }
    if (url == null) {
        Surface(modifier, shape, colors.primaryContainer, colors.onPrimaryContainer) {
            content()
        }
    } else {
        Surface(
            onClick = { onOpen(url) },
            modifier = modifier,
            shape = shape,
            color = colors.primaryContainer,
            contentColor = colors.onPrimaryContainer,
            interactionSource = interactions,
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MaintainerRow(name: String, user: String?, hasLink: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier.size(56.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = name.substring(0, name.offsetByCodePoints(0, 1)).uppercase(),
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = colors.onPrimary,
            )
            // Covers the initial once there is a picture
            AndroidView(
                factory = { context ->
                    ImageView(context).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                    }
                },
                update = { view ->
                    val image = view.context.getDrawable(R.drawable.build_maintainer_image)
                    // The default is a plain color, which means that no overlay sets it
                    if (image != null && image !is ColorDrawable) {
                        view.setImageDrawable(image)
                    } else {
                        GithubAvatarLoader.getInstance()
                            .loadIntoImageView(view.context, view, user)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.build_maintainer_label),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onPrimaryContainer.copy(alpha = 0.8f),
            )
            Text(
                text = name,
                style = MaterialTheme.typography.titleLargeEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (hasLink) {
            Box(
                modifier = Modifier.size(40.dp).background(colors.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_firmware_version_link),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = colors.onPrimary,
                )
            }
        }
    }
}

/** The user name in a link to a GitHub profile. */
private fun githubUser(url: String?): String? {
    val uri = Uri.parse(url ?: return null)
    if (uri.host?.removePrefix("www.").equals("github.com", ignoreCase = true)) {
        return uri.pathSegments.singleOrNull()
    }
    return null
}

private val CARD_RADIUS = 36.dp
