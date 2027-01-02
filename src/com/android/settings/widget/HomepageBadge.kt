/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.widget

import android.content.Context
import android.graphics.Color
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import com.android.settingslib.look.R as LookR
import com.android.settingslib.look.SettingsLook
import com.android.settingslib.widget.AdaptiveIconShapeDrawable
import org.synkaeon.settings.look.FirstPage
import org.synkaeon.settings.look.LookIcons

/**
 * The icon of a homepage row in a [SettingsLook]: a white glyph on a rounded square in HyperOS and
 * on a circle in One UI, and only the glyph in color in ColorOS.
 */
object HomepageBadge {
    // Parts of the size of the icon.
    private const val GLYPH = 0.62f
    private const val CORNER = 0.28f

    private const val KEY_ACCOUNT = "top_level_accounts"

    private const val GRAY_ON_LIGHT = 0xFF404040.toInt()
    private const val GRAY_ON_DARK = 0xFFAAAAAA.toInt()

    /**
     * The icon of the row with [key] in the look, which takes the place of [icon]. If that comes
     * from an icon pack, it is made out of its parts, which are a glyph on a light shape. Returns
     * null with the stock look and for a picture, such as that of an account. An account without a
     * picture, which [isAccount] says, has a person.
     */
    @JvmStatic
    @JvmOverloads
    fun from(
        context: Context, icon: Drawable?, key: String?, isAccount: Boolean = false,
    ): Drawable? {
        val look = SettingsLook.of(context)
        if (look == SettingsLook.STOCK) return null
        if (LookIcons.hasOwnIcon(key)) LookIcons.drawableFor(context, key)?.let { return it }
        if (icon !is LayerDrawable || icon.numberOfLayers != 2) return null
        val shape = icon.getDrawable(0) as? AdaptiveIconShapeDrawable ?: return null
        val own = (shape.paint.colorFilter as? PorterDuffColorFilter)?.color ?: shape.paint.color
        LookIcons.drawableFor(context, if (isAccount) KEY_ACCOUNT else key)?.let { return it }
        val color = FirstPage.iconColor(look, key, own)

        val size = SettingsLook.sizeOf(
            context, LookR.attr.settingsLookIconSize, icon.intrinsicWidth)
        val glyph = icon.getDrawable(1).mutate()
        if (look == SettingsLook.COLOR_OS) {
            glyph.setTint(if (color == Color.GRAY) grayOn(context) else color)
            return LayerDrawable(arrayOf(glyph)).apply { setLayerSize(0, size, size) }
        }

        glyph.setTint(Color.WHITE)
        val badge = GradientDrawable().apply {
            setColor(color)
            if (look == SettingsLook.ONE_UI) this.shape = GradientDrawable.OVAL
            else cornerRadius = CORNER * size
        }
        return LayerDrawable(arrayOf(badge, glyph)).apply {
            val glyphSize = (GLYPH * size).toInt()
            setLayerSize(0, size, size)
            setLayerSize(1, glyphSize, glyphSize)
            setLayerGravity(1, Gravity.CENTER)
        }
    }

    private fun grayOn(context: Context): Int =
        if (context.resources.configuration.isNightModeActive) GRAY_ON_DARK else GRAY_ON_LIGHT
}
