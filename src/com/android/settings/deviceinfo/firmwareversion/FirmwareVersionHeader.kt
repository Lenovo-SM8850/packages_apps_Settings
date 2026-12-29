/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.firmwareversion

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
import android.widget.Toolbar
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.recyclerview.widget.RecyclerView
import com.android.settings.R
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.CollapsingToolbarLayout
import kotlin.math.min

/**
 * The colored top of the Android version screen. It reaches from behind the status bar down to the
 * end of the hero row and follows it when the list scrolls, until only the toolbar is left of it.
 */
internal object FirmwareVersionHeader {

    @JvmStatic
    fun install(activity: Activity, list: RecyclerView) {
        val content = activity.findViewById<View>(android.R.id.content) ?: return
        val appBar = activity.findViewById<AppBarLayout>(R.id.app_bar) ?: return
        val color = activity.getColor(android.R.color.system_primary_fixed_dim)
        val onColor = activity.getColor(android.R.color.system_on_primary_fixed)

        activity
            .findViewById<CollapsingToolbarLayout>(
                com.android.settingslib.collapsingtoolbar.R.id.collapsing_toolbar
            )
            ?.apply {
                setContentScrim(null)
                setCollapsedTitleTextColor(onColor)
                setExpandedTitleColor(onColor)
            }
        activity
            .findViewById<Toolbar>(R.id.action_bar)
            ?.setNavigationIcon(R.drawable.ic_firmware_version_back)
        activity.window.insetsController?.setSystemBarsAppearance(
            APPEARANCE_LIGHT_STATUS_BARS,
            APPEARANCE_LIGHT_STATUS_BARS,
        )

        // The hero takes the place of the large title, so the toolbar stays small
        appBar.setExpanded(false, false)
        ((appBar.layoutParams as? CoordinatorLayout.LayoutParams)?.behavior
                as? AppBarLayout.Behavior)
            ?.setDragCallback(
                object : AppBarLayout.Behavior.DragCallback() {
                    override fun canDrag(appBarLayout: AppBarLayout) = false
                }
            )
        list.isNestedScrollingEnabled = false
        // The header would not stretch with the rows
        list.overScrollMode = View.OVER_SCROLL_NEVER

        val backdrop = Backdrop(activity, color, onColor)
        content.background = backdrop
        val listener =
            ViewTreeObserver.OnPreDrawListener {
                val toolbarBottom = list.topIn(content)
                val hero = list.findViewById<View>(R.id.firmware_version_hero)
                backdrop.update(
                    toolbarBottom,
                    if (hero == null) toolbarBottom else hero.topIn(content) + hero.height,
                )
                true
            }
        list.addOnAttachStateChangeListener(
            object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) =
                    v.viewTreeObserver.addOnPreDrawListener(listener)

                override fun onViewDetachedFromWindow(v: View) =
                    v.viewTreeObserver.removeOnPreDrawListener(listener)
            }
        )
        if (list.isAttachedToWindow) list.viewTreeObserver.addOnPreDrawListener(listener)
    }

    private fun View.topIn(root: View): Int {
        val location = IntArray(2)
        getLocationInWindow(location)
        val top = location[1]
        root.getLocationInWindow(location)
        return top - location[1]
    }

    private class Backdrop(context: Context, color: Int, onColor: Int) : Drawable() {
        private val density = context.resources.displayMetrics.density
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        private val watermark =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = onColor
                alpha = WATERMARK_ALPHA
            }
        private val shape = Path()
        private var end = 0
        private var radius = 0f

        fun update(toolbarBottom: Int, heroBottom: Int) {
            val newEnd = maxOf(toolbarBottom, heroBottom)
            // The corners flatten while the last part of the hero leaves
            val newRadius = min(CORNER_DP * density, (newEnd - toolbarBottom).toFloat())
            if (newEnd == end && newRadius == radius) return
            end = newEnd
            radius = newRadius
            invalidateSelf()
        }

        override fun draw(canvas: Canvas) {
            if (end <= 0) return
            val width = bounds.width().toFloat()
            val y = end.toFloat()
            shape.rewind()
            shape.moveTo(0f, 0f)
            shape.lineTo(width, 0f)
            shape.lineTo(width, y + radius)
            shape.arcTo(width - 2 * radius, y, width, y + 2 * radius, 0f, -90f, false)
            shape.lineTo(radius, y)
            shape.arcTo(0f, y, 2 * radius, y + 2 * radius, 270f, -90f, false)
            shape.close()
            canvas.drawPath(shape, fill)

            canvas.save()
            canvas.clipPath(shape)
            // Twice as wide as the screen and tilted, so that it reads as a texture
            val scale = width * 2f / SynkaeonWordmark.WIDTH
            canvas.translate(width / 2, y - WATERMARK_CENTER_DP * density)
            canvas.rotate(WATERMARK_ANGLE)
            canvas.scale(scale, scale)
            canvas.translate(
                -SynkaeonWordmark.LEFT - SynkaeonWordmark.WIDTH / 2,
                -SynkaeonWordmark.TOP - SynkaeonWordmark.HEIGHT / 2,
            )
            canvas.drawPath(SynkaeonWordmark.synk, watermark)
            canvas.drawPath(SynkaeonWordmark.aeon, watermark)
            canvas.restore()
        }

        override fun setAlpha(alpha: Int) {}

        override fun setColorFilter(colorFilter: ColorFilter?) {}

        @Deprecated("Deprecated in Java")
        override fun getOpacity() = PixelFormat.TRANSLUCENT
    }

    private const val CORNER_DP = 32f
    private const val WATERMARK_ALPHA = 18
    private const val WATERMARK_ANGLE = -12f
    private const val WATERMARK_CENTER_DP = 56f
}
