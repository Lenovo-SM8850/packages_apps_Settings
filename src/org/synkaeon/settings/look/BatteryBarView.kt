/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.look

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import androidx.annotation.VisibleForTesting
import com.android.settings.R
import com.android.settingslib.look.R as LookR
import com.android.settingslib.look.SettingsLook

/** A bar or card that is filled from its start up to the level of the battery, or the storage. */
class BatteryBarView
@JvmOverloads
constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    var percent = 0
        set(value) {
            if (field == value) return
            field = value
            updateColors()
            invalidate()
        }

    private val corner: Float
    private val isStorage: Boolean
    private val empty = Paint()
    private val full = Paint()
    private val outline = Path()

    init {
        val values = context.obtainStyledAttributes(attrs, R.styleable.BatteryBarView)
        corner = values.getDimension(R.styleable.BatteryBarView_android_radius, 0f)
        isStorage = values.getBoolean(R.styleable.BatteryBarView_lookBarOfStorage, false)
        values.recycle()
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        updateColors()
    }

    private fun updateColors() {
        if (isStorage) {
            empty.color =
                SettingsLook.colorOf(context, LookR.attr.settingsLookTrackColor, Color.LTGRAY)
            full.color =
                SettingsLook.colorOf(context, LookR.attr.settingsLookAccentColor, Color.BLUE)
            return
        }
        val isLow = percent <= LOW_PERCENT
        empty.color =
            context.getColor(if (isLow) R.color.look_battery_low_empty else R.color.look_battery_empty)
        full.color =
            context.getColor(if (isLow) R.color.look_battery_low_full else R.color.look_battery_full)
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        val radius = corner.coerceAtMost(height / 2f)
        outline.rewind()
        outline.addRoundRect(
            0f, 0f, width.toFloat(), height.toFloat(), radius, radius, Path.Direction.CW)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.clipPath(outline)
        canvas.drawPaint(empty)
        val (start, end) = filledPart(width, percent, layoutDirection == LAYOUT_DIRECTION_RTL)
        canvas.drawRect(start, 0f, end, height.toFloat(), full)
    }

    companion object {
        private const val LOW_PERCENT = 20

        /** From where to where a bar of [width] is filled. */
        @VisibleForTesting
        fun filledPart(width: Int, percent: Int, isRtl: Boolean): Pair<Float, Float> {
            val length = width * percent / 100f
            return if (isRtl) width - length to width.toFloat() else 0f to length
        }
    }
}
