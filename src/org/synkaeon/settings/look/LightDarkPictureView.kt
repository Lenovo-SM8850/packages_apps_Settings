/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.look

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import androidx.core.graphics.ColorUtils
import com.android.settingslib.look.R as LookR
import com.android.settingslib.look.SettingsLook

/** A small drawn screen with two cards on it, in the light or the dark theme. */
class LightDarkPictureView
@JvmOverloads
constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    /** A square picture, and not one in the shape of a phone. */
    var isSquare = false
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    var isDarkPicture = false
        set(value) {
            field = value
            invalidate()
        }

    /** Whether a line around the picture shows that it is the chosen one. */
    var hasFrameAround = false
        set(value) {
            field = value
            invalidate()
        }

    private val density = resources.displayMetrics.density
    private val accent =
        SettingsLook.colorOf(context, LookR.attr.settingsLookAccentColor, Color.BLUE)
    private val sky = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val frame =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = FRAME_DP * density
            color = accent
        }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val space = MeasureSpec.getSize(widthMeasureSpec)
        val width = minOf(space, ((if (isSquare) SQUARE_DP else PHONE_DP) * density).toInt())
        val height = if (isSquare) width else (width * PHONE_RATIO).toInt()
        setMeasuredDimension(width, height)
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        sky.shader =
            LinearGradient(
                0f, 0f, 0f, height.toFloat(), accent,
                ColorUtils.blendARGB(accent, Color.WHITE, 0.45f), Shader.TileMode.CLAMP)
    }

    override fun onDraw(canvas: Canvas) {
        val radius = CORNER_DP * density
        if (hasFrameAround) {
            val half = frame.strokeWidth / 2
            canvas.drawRoundRect(
                half, half, width - half, height - half, radius + half, radius + half, frame)
        }
        // The space for the frame is always there, so nothing moves with the choice.
        val gap = if (isSquare) FRAME_SPACE_DP * density else 0f
        canvas.drawRoundRect(gap, gap, width - gap, height - gap, radius, radius, sky)
        if (isDarkPicture) {
            fill.color = NIGHT
            canvas.drawRoundRect(gap, gap, width - gap, height - gap, radius, radius, fill)
        }

        val side = gap + (width - 2 * gap) * 0.08f
        val cardHeight = width * 0.26f
        val space = width * 0.05f
        val top = (height - 2 * cardHeight - space) / 2
        drawCard(canvas, side, top, cardHeight)
        drawCard(canvas, side, top + cardHeight + space, cardHeight)
    }

    private fun drawCard(canvas: Canvas, side: Float, top: Float, cardHeight: Float) {
        val corner = cardHeight * 0.25f
        val right = width - side
        fill.color = if (isDarkPicture) DARK_CARD else LIGHT_CARD
        canvas.drawRoundRect(side, top, right, top + cardHeight, corner, corner, fill)

        fill.color =
            if (isDarkPicture) DARK_LINE else ColorUtils.setAlphaComponent(accent, LINE_ALPHA)
        val line = cardHeight * 0.13f
        val length = right - side
        val isRtl = layoutDirection == LAYOUT_DIRECTION_RTL
        for ((part, y) in LINES) {
            val lineTop = top + cardHeight * y
            val start = side + length * 0.1f
            val end = start + length * part
            val left = if (isRtl) width - end else start
            canvas.drawRoundRect(
                left, lineTop, left + end - start, lineTop + line, line / 2, line / 2, fill)
        }
    }

    private companion object {
        const val SQUARE_DP = 186
        const val PHONE_DP = 104
        const val PHONE_RATIO = 1.7f
        const val CORNER_DP = 18
        const val FRAME_DP = 2
        const val FRAME_SPACE_DP = 5
        const val LINE_ALPHA = 0xCC

        val NIGHT = Color.argb(0x59, 0, 0, 0x20)
        val LIGHT_CARD = Color.argb(0x80, 0xFF, 0xFF, 0xFF)
        val DARK_CARD = Color.argb(0x80, 0x10, 0x18, 0x30)
        val DARK_LINE = Color.argb(0xB0, 0xFF, 0xFF, 0xFF)

        // How long a line of text is, and where it is in the card.
        val LINES = listOf(0.8f to 0.28f, 0.54f to 0.56f)
    }
}
