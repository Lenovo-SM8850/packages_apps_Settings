/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.widget

import android.content.Context
import android.content.Intent
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.core.BasePreferenceController

/** A link that opens an intent, hidden when nothing handles it. */
class IntentLinkPreferenceController(context: Context, key: String) :
    BasePreferenceController(context, key) {

    private var intent: Intent? = null

    override fun displayPreference(screen: PreferenceScreen) {
        intent = screen.findPreference<Preference>(preferenceKey)?.intent
        super.displayPreference(screen)
    }

    override fun getAvailabilityStatus(): Int =
        // Intent.resolveActivity() takes a named component on trust.
        if (intent?.let { mContext.packageManager.resolveActivity(it, 0) } != null) {
            AVAILABLE
        } else {
            UNSUPPORTED_ON_DEVICE
        }
}
