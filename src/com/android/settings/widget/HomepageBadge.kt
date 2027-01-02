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
import androidx.annotation.ColorInt
import androidx.core.graphics.ColorUtils
import com.android.settingslib.look.R as LookR
import com.android.settingslib.look.SettingsLook
import com.android.settingslib.widget.AdaptiveIconShapeDrawable

/** The icon of a homepage row in a [SettingsLook]: a filled badge with a white glyph. */
object HomepageBadge {
    // Parts of the size of the badge.
    private const val GLYPH = 0.6f
    private const val CORNER = 0.3f

    // White on this tone has a contrast of 4.5:1.
    private const val TONE = 50f
    private const val MIN_CHROMA = 48f
    private const val GRAY_CHROMA = 12f

    /**
     * Makes a badge out of the parts of [icon], which are a glyph on a light shape. Returns null
     * with the stock look and for an icon that is made in another way.
     */
    @JvmStatic
    fun from(context: Context, icon: Drawable?): Drawable? {
        val look = SettingsLook.of(context)
        if (look == SettingsLook.STOCK) return null
        if (icon !is LayerDrawable || icon.numberOfLayers != 2) return null
        val shape = icon.getDrawable(0) as? AdaptiveIconShapeDrawable ?: return null
        val light = (shape.paint.colorFilter as? PorterDuffColorFilter)?.color ?: shape.paint.color

        val size = SettingsLook.sizeOf(
            context, LookR.attr.settingsLookIconSize, icon.intrinsicWidth)
        val badge = GradientDrawable().apply {
            setColor(strong(light))
            if (look == SettingsLook.ONE_UI) this.shape = GradientDrawable.OVAL
            else cornerRadius = CORNER * size
        }
        val glyph = icon.getDrawable(1).mutate().apply { setTint(Color.WHITE) }
        return LayerDrawable(arrayOf(badge, glyph)).apply {
            val glyphSize = (GLYPH * size).toInt()
            setLayerSize(0, size, size)
            setLayerSize(1, glyphSize, glyphSize)
            setLayerGravity(1, Gravity.CENTER)
        }
    }

    /** The same hue as [color], dark and colorful enough for a white glyph. A gray stays gray. */
    @ColorInt
    private fun strong(@ColorInt color: Int): Int {
        val hct = FloatArray(3)
        ColorUtils.colorToM3HCT(color, hct)
        val chroma = if (hct[1] < GRAY_CHROMA) hct[1] else hct[1].coerceAtLeast(MIN_CHROMA)
        return ColorUtils.M3HCTToColor(hct[0], chroma, TONE)
    }
}
