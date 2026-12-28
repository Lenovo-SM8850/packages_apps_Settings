/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.firmwareversion

import android.annotation.SuppressLint
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.AttributeSet
import android.widget.ImageView
import com.android.settings.R

/** The Synkaeon logo, in its own colors or in the wallpaper colors. */
@SuppressLint("AppCompatCustomView")
class SynkaeonLogoView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    ImageView(context, attrs) {

    private val observer =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = updateLogo()
        }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        context.contentResolver.registerContentObserver(
            Settings.System.getUriFor(KEY_THEMED_LOGO), false, observer)
        updateLogo()
    }

    override fun onDetachedFromWindow() {
        context.contentResolver.unregisterContentObserver(observer)
        super.onDetachedFromWindow()
    }

    private fun updateLogo() {
        val themed = Settings.System.getInt(context.contentResolver, KEY_THEMED_LOGO, 0) != 0
        setImageResource(
            if (themed) R.drawable.synkaeon_logo_themed else R.drawable.synkaeon_logo)
    }

    private companion object {
        const val KEY_THEMED_LOGO = "synkaeon_themed_logo"
    }
}
