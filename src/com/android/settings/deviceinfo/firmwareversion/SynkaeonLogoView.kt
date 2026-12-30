/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.firmwareversion

import android.animation.ValueAnimator
import android.content.Context
import android.database.ContentObserver
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.AttributeSet
import android.view.View
import android.view.ViewOutlineProvider
import com.android.settings.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * The Synkaeon banner, in its own colors or in the wallpaper colors: the light wipe of the boot
 * animation over the streaks of the build announcements. It stands still, with the logo lit, when
 * animations are turned off.
 */
class SynkaeonLogoView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    View(context, attrs) {

    private class Streak(
        val x: Float,
        val y: Float,
        val duration: Float,
        val start: Float,
        val length: Float,
        val tint: Int,
    )

    private class Look(
        val logo: Drawable,
        val background: Int,
        val tints: IntArray,
        val glows: List<Paint>,
        val wipe: Shader,
        val comet: Shader,
    )

    private val observer =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = updateLook()
        }

    private val streaks =
        Random(17).let { random ->
            List(STREAKS) {
                val angle = 2 * PI * (it + random.nextDouble(-.4, .4)) / STREAKS
                Streak(
                    x = cos(angle).toFloat(),
                    y = sin(angle).toFloat(),
                    duration = 2600f + random.nextFloat() * 2600f,
                    start = random.nextFloat(),
                    length = 14f + random.nextFloat() * 14f,
                    tint = random.nextInt(TINTS),
                )
            }
        }

    private val streakPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 2.5f
            strokeCap = Paint.Cap.ROUND
        }
    private val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shaderMatrix = Matrix()
    private var look: Look? = null
    private var startTime = 0L

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        requestedFrameRate = 60f
        val radius = CORNER_DP * resources.displayMetrics.density
        outlineProvider =
            object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) =
                    outline.setRoundRect(0, 0, view.width, view.height, radius)
            }
        clipToOutline = true
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        context.contentResolver.registerContentObserver(
            Settings.System.getUriFor(KEY_THEMED_LOGO), false, observer)
        startTime = SystemClock.uptimeMillis()
        updateLook()
    }

    override fun onDetachedFromWindow() {
        context.contentResolver.unregisterContentObserver(observer)
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val maxWidth = (MAX_WIDTH_DP * resources.displayMetrics.density).roundToInt()
        val width = min(MeasureSpec.getSize(widthMeasureSpec), maxWidth)
        setMeasuredDimension(width, (width * HEIGHT / WIDTH).roundToInt())
    }

    private fun updateLook() {
        val themed = Settings.System.getInt(context.contentResolver, KEY_THEMED_LOGO, 0) != 0
        fun color(themedColor: Int, original: Long) =
            if (themed) context.getColor(themedColor) else original.toInt()

        val logo =
            context.getDrawable(
                if (themed) R.drawable.synkaeon_logo_themed else R.drawable.synkaeon_logo)!!
        logo.setBounds(0, 0, LOGO_WIDTH.roundToInt(), LOGO_HEIGHT.roundToInt())
        val background = color(R.color.synkaeon_logo_plate, 0xFF0A0A0F)
        val violet = color(R.color.synkaeon_logo_outline_middle, 0xFF9C92FF)
        val deep = color(R.color.synkaeon_logo_outline_bottom, 0xFF5B4FD6)
        val white = color(R.color.synkaeon_logo_first_1, 0xFFFFFFFF)
        look =
            Look(
                logo,
                background,
                intArrayOf(violet, violet, white, color(R.color.synkaeon_logo_second_4, 0xFF6F62E8)),
                listOf(
                    glow(1080f, 120f, 760f, 420f, withAlpha(deep, .62f)),
                    glow(460f, 400f, 620f, 330f, withAlpha(violet, .34f)),
                ),
                // Across the slanted edge: the lit logo, the light, then the dark logo
                LinearGradient(
                    0f, 0f, WIPE_WIDTH / SLANT_SQUARE, WIPE_WIDTH * SLANT / SLANT_SQUARE,
                    intArrayOf(withAlpha(white, 0f), white, white, withAlpha(background, .86f)),
                    floatArrayOf(0f, .7f, .97f, 1f),
                    Shader.TileMode.CLAMP,
                ),
                SweepGradient(
                    LOGO_WIDTH / 2, LOGO_HEIGHT / 2,
                    intArrayOf(withAlpha(white, 0f), withAlpha(white, 0f), white),
                    floatArrayOf(0f, .86f, 1f),
                ),
            )
        invalidate()
    }

    private fun glow(x: Float, y: Float, radiusX: Float, radiusY: Float, color: Int) =
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            shader =
                RadialGradient(0f, 0f, 1f, color, withAlpha(color, 0f), Shader.TileMode.CLAMP)
                    .apply {
                        setLocalMatrix(
                            Matrix().apply {
                                setScale(radiusX, radiusY)
                                postTranslate(x, y)
                            })
                    }
        }

    override fun onDraw(canvas: Canvas) {
        val look = look ?: return
        val animate = ValueAnimator.areAnimatorsEnabled()
        val time = if (animate) SystemClock.uptimeMillis() - startTime else 0L
        val phase = (time % LOOP_MS) / LOOP_MS.toFloat()
        val dark = progress(phase, .6f, .65f)
        val lit = progress(phase, .71f, .87f)

        canvas.drawColor(look.background)
        canvas.scale(width / WIDTH, width / WIDTH)
        for (glow in look.glows) {
            glow.alpha = (255 * (1f - .55f * (dark - lit))).roundToInt()
            canvas.drawRect(0f, 0f, WIDTH, HEIGHT, glow)
        }
        for (streak in streaks) drawStreak(canvas, look, streak, time)

        canvas.translate(180f, 139f)
        canvas.scale(LOGO_SCALE, LOGO_SCALE)
        look.logo.draw(canvas)
        if (!animate) return

        if (dark > 0f && lit < 1f) {
            shaderMatrix.setTranslate(-WIPE_WIDTH + (LOGO_WIDTH + 2 * WIPE_WIDTH) * lit, 0f)
            look.wipe.setLocalMatrix(shaderMatrix)
            lightPaint.shader = look.wipe
            lightPaint.alpha = (255 * dark).roundToInt()
            canvas.drawPath(SynkaeonWordmark.outline, lightPaint)
            canvas.drawPath(SynkaeonWordmark.synk, lightPaint)
            canvas.drawPath(SynkaeonWordmark.aeon, lightPaint)
        }
        // Stretched to the shape of the logo, so that the light keeps its pace around it
        shaderMatrix.setRotate(720f * phase, LOGO_WIDTH / 2, LOGO_HEIGHT / 2)
        shaderMatrix.postScale(
            LOGO_WIDTH / LOGO_HEIGHT, 1f, LOGO_WIDTH / 2, LOGO_HEIGHT / 2)
        look.comet.setLocalMatrix(shaderMatrix)
        lightPaint.shader = look.comet
        lightPaint.alpha = 255
        canvas.drawPath(SynkaeonWordmark.outline, lightPaint)

        postInvalidateOnAnimation()
    }

    private fun drawStreak(canvas: Canvas, look: Look, streak: Streak, time: Long) {
        val p = (streak.start + time / streak.duration) % 1f
        val near = 120f + 880f * p.pow(1.5f)
        val far = near + streak.length * (.3f + 2.7f * p)
        streakPaint.color = look.tints[streak.tint]
        streakPaint.alpha = (230 * sin(PI * p).toFloat().coerceAtLeast(0f).pow(.7f)).roundToInt()
        canvas.drawLine(
            WIDTH / 2 + streak.x * near, HEIGHT / 2 + streak.y * near,
            WIDTH / 2 + streak.x * far, HEIGHT / 2 + streak.y * far,
            streakPaint)
    }

    private companion object {
        const val KEY_THEMED_LOGO = "synkaeon_themed_logo"

        // The size of the banner that everything is placed on, and of the logo on it
        const val WIDTH = 1600f
        const val HEIGHT = 480f
        const val LOGO_WIDTH = 798.2f
        const val LOGO_HEIGHT = 130f
        const val LOGO_SCALE = 1.5535f

        const val CORNER_DP = 28f
        const val MAX_WIDTH_DP = 560f
        const val LOOP_MS = 9000L
        const val STREAKS = 90
        const val TINTS = 4

        // The light leans like the letters do
        const val WIPE_WIDTH = 60f
        const val SLANT = .268f
        const val SLANT_SQUARE = 1f + SLANT * SLANT

        fun progress(value: Float, from: Float, to: Float) =
            ((value - from) / (to - from)).coerceIn(0f, 1f)

        fun withAlpha(color: Int, alpha: Float) =
            Color.argb(
                (255 * alpha).roundToInt(),
                Color.red(color), Color.green(color), Color.blue(color))
    }
}
