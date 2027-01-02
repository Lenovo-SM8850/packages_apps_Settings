/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.RippleDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import com.android.settings.R
import com.android.settingslib.collapsingtoolbar.SettingsLookToolbar
import com.android.settingslib.look.R as LookR
import com.android.settingslib.look.SettingsLook
import com.android.settingslib.look.SettingsLookFont
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.CollapsingToolbarLayout
import com.google.android.material.card.MaterialCardView

/**
 * The top of the first page in a look: the large title, which shrinks into the bar, and the search
 * field, which is the first part of the page and scrolls away with it.
 */
class HomepageLookHeader private constructor(private val activity: Activity) {

    private val title: CollapsingToolbarLayout
    private var topInset = 0

    init {
        val appBar = activity.requireViewById<AppBarLayout>(R.id.app_bar)
        moveSearchIntoPage(appBar)
        title = activity.layoutInflater
            .inflate(R.layout.homepage_look_header, appBar, false) as CollapsingToolbarLayout
        appBar.addView(title, 0)
        SettingsLookToolbar.applyTo(title, appBar)
        styleSearch(activity.requireViewById(R.id.search_action_bar))
        update()
    }

    private fun moveSearchIntoPage(appBar: AppBarLayout) {
        val search = activity.requireViewById<View>(R.id.app_bar_container)
        val page = activity.requireViewById<ViewGroup>(R.id.homepage_container)
        appBar.removeView(search)
        page.addView(
            search, 0,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        // The stock page reaches below the search field that is above it.
        page.updateLayoutParams<ViewGroup.MarginLayoutParams> { topMargin = 0 }
        search.background = null
        search.updatePadding(
            top = 0,
            bottom = SettingsLook.sizeOf(activity, LookR.attr.settingsLookGroupGap, 0))
    }

    /** Keeps the title below the status bar, which is [inset] high. */
    fun setTopInset(inset: Int) {
        topInset = inset
        update()
    }

    /** To be called when the size of the page changed. A low page has no large title. */
    fun update() {
        val large = SettingsLook.headerHeightOf(activity)
        val hasTitle = large > 0
        // Without a title it still covers what scrolls below the status bar.
        title.isTitleEnabled = hasTitle
        title.updateLayoutParams { height = topInset + large }
        title.requireViewById<View>(R.id.homepage_look_toolbar).apply {
            visibility = if (hasTitle) View.VISIBLE else View.GONE
            updateLayoutParams<ViewGroup.MarginLayoutParams> { topMargin = topInset }
        }
    }

    /** Draws the title on the [color] of the page, which two panes have another one of. */
    fun setBackgroundColor(@ColorInt color: Int) {
        title.setBackgroundColor(color)
        title.setContentScrimColor(color)
        activity.requireViewById<View>(R.id.app_bar_container).background = null
    }

    companion object {
        private const val SEARCH_PADDING_DP = 14

        /** Changes the page of [activity], or returns null with the stock look. */
        @JvmStatic
        fun install(activity: Activity): HomepageLookHeader? =
            if (SettingsLook.of(activity) == SettingsLook.STOCK) null
            else HomepageLookHeader(activity)

        /** Draws the search field of search_bar.xml as the look has it, [field] is its inner part. */
        fun styleSearch(field: View) {
            val context = field.context
            if (SettingsLook.of(context) == SettingsLook.STOCK) return
            val card = field.parent as? MaterialCardView ?: return
            val height = SettingsLook.sizeOf(context, LookR.attr.settingsLookSearchHeight, 0)
            card.radius = height / 2f
            card.strokeWidth = 0
            card.setCardBackgroundColor(
                SettingsLook.colorOf(
                    context, LookR.attr.settingsLookSearchColor, Color.TRANSPARENT))
            // The stock background of the field is darker than the page.
            val ripple = context.getColor(
                com.android.settingslib.widget.theme.R.color.settingslib_preference_ripple_color)
            field.background = RippleDrawable(
                ColorStateList.valueOf(ripple), null, ColorDrawable(Color.WHITE))
            field.minimumHeight = height
            val padding = (SEARCH_PADDING_DP * context.resources.displayMetrics.density).toInt()
            field.setPaddingRelative(padding, 0, padding, 0)
            field.requireViewById<TextView>(R.id.search_bar_title).setTextColor(
                SettingsLook.colorOf(
                    context, LookR.attr.settingsLookSecondaryTextColor, Color.GRAY))
            SettingsLookFont.applyTo(field)
        }
    }
}
