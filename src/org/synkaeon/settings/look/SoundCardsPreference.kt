/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.look

import android.content.Context
import android.database.ContentObserver
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.VisibleForTesting
import androidx.preference.Preference
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceViewHolder
import com.android.settings.R
import com.android.settingslib.utils.ThreadUtils
import com.android.settingslib.widget.GroupSectionDividerMixin

/**
 * The sounds for notifications, calls and alarms as one large and two small cards, which HyperOS
 * has at the top of the sound page. Each card stands for one of the [rows] of the stock page,
 * which are hidden and still open the picker. What is left of their group is [rest], which is only
 * shown with a visible row, such as the ringtone of a second SIM card.
 */
class SoundCardsPreference(
    context: Context,
    private val rows: List<Preference>,
    private val rest: PreferenceGroup?,
) : Preference(context), GroupSectionDividerMixin {

    private class Card(val id: Int, val key: String, val type: Int, val setting: String)

    private val names = mutableMapOf<String, CharSequence>()
    private val observer =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = readNames()
        }

    init {
        layoutResource = R.layout.look_sound_cards
        isSelectable = false
    }

    override fun onAttached() {
        super.onAttached()
        for (card in CARDS) {
            context.contentResolver.registerContentObserver(
                Settings.System.getUriFor(card.setting), false, observer)
        }
        readNames()
    }

    override fun onDetached() {
        super.onDetached()
        context.contentResolver.unregisterContentObserver(observer)
    }

    private fun readNames() {
        ThreadUtils.postOnBackgroundThread {
            val found = CARDS.associate { it.key to nameOf(it.type) }
            ThreadUtils.postOnMainThread {
                for ((key, name) in found) if (name != null) names[key] = name
                notifyChanged()
                hideEmptyRest()
            }
        }
    }

    private fun hideEmptyRest() {
        if (rest == null) return
        rest.isVisible =
            (0 until rest.preferenceCount).any { rest.getPreference(it).isVisible }
    }

    private fun nameOf(type: Int): CharSequence? =
        try {
            // Without a sound this is the word for none.
            Ringtone.getTitle(
                context,
                RingtoneManager.getActualDefaultRingtoneUri(context, type),
                false /* followSettingsUri */,
                true /* allowRemote */,
            )
        } catch (e: IllegalArgumentException) {
            null
        }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        for (card in CARDS) {
            val view = holder.itemView.requireViewById<View>(card.id)
            val row = rows.firstOrNull { it.key == card.key }
            // A phone without calls has no ringtone.
            view.visibility = if (row?.isVisible == true) View.VISIBLE else View.GONE
            if (row == null) continue
            view.requireViewById<TextView>(R.id.look_sound_title).text = row.title
            view.requireViewById<TextView>(R.id.look_sound_summary).apply {
                text = names[card.key] ?: row.summary
                visibility = if (text.isNullOrBlank()) View.GONE else View.VISIBLE
            }
            view.requireViewById<ImageView>(R.id.look_sound_icon)
                .setImageResource(iconOf(card.type))
            view.isEnabled = row.isEnabled
            view.setOnClickListener { row.performClick() }
        }
    }

    private fun iconOf(type: Int): Int =
        when (type) {
            RingtoneManager.TYPE_RINGTONE -> R.drawable.look_sound_call
            RingtoneManager.TYPE_ALARM -> R.drawable.look_sound_alarm
            else -> R.drawable.look_sound_notification
        }

    companion object {
        private val CARDS =
            listOf(
                Card(
                    R.id.look_sound_notification, "notification_ringtone",
                    RingtoneManager.TYPE_NOTIFICATION, Settings.System.NOTIFICATION_SOUND),
                Card(
                    R.id.look_sound_call, "phone_ringtone",
                    RingtoneManager.TYPE_RINGTONE, Settings.System.RINGTONE),
                Card(
                    R.id.look_sound_alarm, "alarm_ringtone",
                    RingtoneManager.TYPE_ALARM, Settings.System.ALARM_ALERT),
            )

        /** The keys of the rows that the cards stand for. */
        @VisibleForTesting
        val KEYS = CARDS.map { it.key }
    }
}
