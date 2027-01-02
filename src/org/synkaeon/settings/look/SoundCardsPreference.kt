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
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.VisibleForTesting
import androidx.core.view.updateLayoutParams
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

    private class Card(val keys: List<String>, val type: Int, val setting: String)

    private val names = mutableMapOf<Int, CharSequence>()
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
            val found = CARDS.associate { it.type to nameOf(it.type) }
            ThreadUtils.postOnMainThread {
                for ((type, name) in found) if (name != null) names[type] = name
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
        // A phone without calls has no ringtone.
        val shown = CARDS.mapNotNull { card -> rowOf(card, rows)?.let { card to it } }
        val hasLarge = shown.size == SLOTS.size
        arrangeSmall(holder.itemView.requireViewById(R.id.look_sound_small), isBeside = !hasLarge)
        // With less than three cards the large one stays empty, and the others are side by side.
        val slots = if (hasLarge) SLOTS else SLOTS.drop(1)
        if (!hasLarge) holder.itemView.requireViewById<View>(SLOTS[0]).visibility = View.GONE
        slots.forEachIndexed { index, slot ->
            val view = holder.itemView.requireViewById<View>(slot)
            val content = shown.getOrNull(index)
            view.visibility = if (content == null) View.GONE else View.VISIBLE
            if (content != null) bindCard(view, content.first, content.second)
        }
    }

    private fun bindCard(view: View, card: Card, row: Preference) {
        view.requireViewById<TextView>(R.id.look_sound_title).text = titleOf(card, row)
        view.requireViewById<TextView>(R.id.look_sound_summary).apply {
            text = names[card.type] ?: row.summary
            visibility = if (text.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        view.requireViewById<ImageView>(R.id.look_sound_icon).setImageResource(iconOf(card.type))
        view.isEnabled = row.isEnabled
        view.setOnClickListener { row.performClick() }
    }

    /** The ringtone has a short name, and the number of its SIM card if another one is there. */
    private fun titleOf(card: Card, row: Preference): CharSequence? {
        if (card.type != RingtoneManager.TYPE_RINGTONE) return row.title
        val name = context.getString(R.string.sim_ringtone_title)
        val second = rest?.findPreference<Preference>(KEY_SECOND_RINGTONE)
        return if (second == null || !second.isVisible || !second.isEnabled) name
        else "$name - ${context.getString(R.string.sim_card_number_title, 1)}"
    }

    /** Puts the two small cards side by side or one above the other, with the same space. */
    private fun arrangeSmall(cards: LinearLayout, isBeside: Boolean) {
        cards.orientation = if (isBeside) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        val space = (SPACE_DP * context.resources.displayMetrics.density).toInt()
        for (i in 0 until cards.childCount) {
            cards.getChildAt(i).updateLayoutParams<LinearLayout.LayoutParams> {
                width = if (isBeside) 0 else ViewGroup.LayoutParams.MATCH_PARENT
                height = if (isBeside) ViewGroup.LayoutParams.MATCH_PARENT else 0
                marginStart = if (isBeside && i > 0) space else 0
                topMargin = if (!isBeside && i > 0) space else 0
            }
        }
    }

    private fun iconOf(type: Int): Int =
        when (type) {
            RingtoneManager.TYPE_RINGTONE -> R.drawable.look_sound_call
            RingtoneManager.TYPE_ALARM -> R.drawable.look_sound_alarm
            else -> R.drawable.look_sound_notification
        }

    companion object {
        private const val SPACE_DP = 12

        // It has no card, so it stays in the list.
        private const val KEY_SECOND_RINGTONE = "ringtone2"

        private val SLOTS =
            listOf(R.id.look_sound_large, R.id.look_sound_first, R.id.look_sound_second)

        // Builds with the apps of Google have two rows for the same sound and show one of them.
        private val CARDS =
            listOf(
                Card(
                    listOf("notification_ringtone", "pixel_phone_notification"),
                    RingtoneManager.TYPE_NOTIFICATION, Settings.System.NOTIFICATION_SOUND),
                Card(
                    listOf("phone_ringtone", "pixel_phone_ringtone"),
                    RingtoneManager.TYPE_RINGTONE, Settings.System.RINGTONE),
                Card(
                    listOf("alarm_ringtone"),
                    RingtoneManager.TYPE_ALARM, Settings.System.ALARM_ALERT),
            )

        /** The keys of the rows that the cards stand for. */
        @VisibleForTesting
        val KEYS = CARDS.flatMap { it.keys }

        private fun rowOf(card: Card, rows: List<Preference>): Preference? =
            rows.firstOrNull { it.key in card.keys && it.isVisible }

        /** The keys of the [rows] that have a card now, in the order of the cards. */
        @VisibleForTesting
        fun shownKeys(rows: List<Preference>): List<String> =
            CARDS.mapNotNull { rowOf(it, rows)?.key }
    }
}
