/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.look

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import com.android.settings.R
import kotlin.math.hypot

/**
 * A page full of soft colors that turn slowly. The colors are drawn once and then only turned, so
 * neither the animation nor scrolling draws them again. It stops while the page is not seen.
 */
class AboutSkyView(context: Context) : FrameLayout(context) {

    private val colors = ColorsView(context)
    private val turning =
        ObjectAnimator.ofFloat(colors, View.ROTATION, 0f, 360f).apply {
            duration = TURN_MILLIS
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
        }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        setBackgroundColor(context.getColor(R.color.look_about_sky))
        addView(
            colors,
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        // Large enough to cover the corners of the page at every angle.
        val scale = hypot(width.toFloat(), height.toFloat()) / minOf(width, height)
        colors.scaleX = scale
        colors.scaleY = scale
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (!isVisible) turning.pause()
        else if (turning.isStarted) turning.resume()
        else turning.start()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        turning.cancel()
    }

    private class ColorsView(context: Context) : View(context) {
        private val first = Paint()
        private val second = Paint()
        private val firstColor = context.getColor(R.color.look_about_sky_first)
        private val secondColor = context.getColor(R.color.look_about_sky_second)

        override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
            if (width == 0 || height == 0) return
            val radius = maxOf(width, height) * 0.5f
            first.shader = spot(width * 0.15f, height * 0.35f, radius, firstColor)
            second.shader = spot(width * 0.85f, height * 0.4f, radius * 0.8f, secondColor)
        }

        private fun spot(x: Float, y: Float, radius: Float, color: Int) =
            RadialGradient(x, y, radius, color, color and 0xFFFFFF, Shader.TileMode.CLAMP)

        override fun onDraw(canvas: Canvas) {
            canvas.drawPaint(first)
            canvas.drawPaint(second)
        }
    }

    private companion object {
        const val TURN_MILLIS = 60_000L
    }
}
