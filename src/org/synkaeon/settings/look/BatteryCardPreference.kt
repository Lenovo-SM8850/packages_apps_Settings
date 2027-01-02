/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.look

import android.content.Context
import android.text.method.LinkMovementMethod
import android.util.AttributeSet
import android.view.View
import android.widget.TextView
import androidx.preference.PreferenceViewHolder
import com.android.settings.R
import com.android.settingslib.look.SettingsLook
import com.android.settingslib.widget.OptionalSectionDividerMixin
import com.android.settingslib.widget.UsageProgressBarPreference

/**
 * The level at the top of the battery page. In a look it is the card of that system, which also
 * has the text about the time that is left. With the stock look nothing changes.
 */
class BatteryCardPreference
@JvmOverloads
constructor(context: Context, attrs: AttributeSet? = null) :
    UsageProgressBarPreference(context, attrs), OptionalSectionDividerMixin {

    private val look = SettingsLook.of(context)
    private var level: CharSequence? = null
    private var capacity: CharSequence? = null
    private var status: CharSequence? = null
    private var statusDescription: CharSequence? = null
    private var percent = 0

    init {
        when (look) {
            SettingsLook.STOCK -> {}
            SettingsLook.HYPER_OS -> layoutResource = R.layout.look_battery_card_filled
            else -> layoutResource = R.layout.look_battery_card
        }
    }

    /** The filled card of HyperOS is on the page itself, the others are a row of a card. */
    override fun isSectionDivider(): Boolean =
        look == SettingsLook.STOCK || look == SettingsLook.HYPER_OS

    override fun setUsageSummary(usageSummary: CharSequence?) {
        level = usageSummary
        super.setUsageSummary(usageSummary)
    }

    override fun setTotalSummary(totalSummary: CharSequence?) {
        capacity = totalSummary
        super.setTotalSummary(totalSummary)
    }

    override fun setPercent(usage: Long, total: Long) {
        if (total > 0) percent = (100 * usage / total).toInt().coerceIn(0, 100)
        super.setPercent(usage, total)
    }

    /** Shows [text] about the time that is left. Returns false if the page has to show it. */
    fun showStatus(text: CharSequence?, description: CharSequence?): Boolean {
        if (look == SettingsLook.STOCK) return false
        status = text
        statusDescription = description
        notifyChanged()
        return true
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        if (look == SettingsLook.STOCK) {
            super.onBindViewHolder(holder)
            return
        }
        holder.bindText(R.id.battery_level, level)
        holder.bindText(R.id.battery_capacity, capacity)
        holder.bindText(R.id.battery_status, status)?.apply {
            contentDescription = statusDescription
            movementMethod = LinkMovementMethod.getInstance()
        }
        (holder.findViewById(R.id.battery_bar) as BatteryBarView).percent = percent
    }

    private fun PreferenceViewHolder.bindText(id: Int, text: CharSequence?): TextView? =
        (findViewById(id) as? TextView)?.apply {
            this.text = text
            visibility = if (text.isNullOrBlank()) View.GONE else View.VISIBLE
        }
}
