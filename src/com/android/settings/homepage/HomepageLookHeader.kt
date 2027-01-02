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
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import com.android.settings.R
import com.android.settingslib.collapsingtoolbar.SettingsLookToolbar
import com.android.settingslib.look.R as LookR
import com.android.settingslib.look.SettingsLook
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.CollapsingToolbarLayout
import com.google.android.material.card.MaterialCardView

/**
 * The top of the first page in a look: the large title, which shrinks while scrolling, and the
 * search field below it or at the bottom of the page.
 */
class HomepageLookHeader private constructor(private val activity: Activity) {

    private val resources = activity.resources
    private val searchContainer = activity.requireViewById<View>(R.id.app_bar_container)
    private val isSearchAtBottom = SettingsLook.has(activity, LookR.attr.settingsLookSearchAtBottom)
    private val title: CollapsingToolbarLayout
    private var topInset = 0

    init {
        val appBar = activity.requireViewById<AppBarLayout>(R.id.app_bar)
        title = activity.layoutInflater
            .inflate(R.layout.homepage_look_header, appBar, false) as CollapsingToolbarLayout
        appBar.addView(title, 0)
        SettingsLookToolbar.applyTo(title, appBar)
        styleSearch()
        if (isSearchAtBottom) moveSearchToBottom(appBar)
        update()
    }

    private fun styleSearch() {
        val field = activity.requireViewById<View>(R.id.search_action_bar)
        val card = field.parent as? MaterialCardView ?: return
        val height = SettingsLook.sizeOf(activity, LookR.attr.settingsLookSearchHeight, 0)
        card.radius = height / 2f
        card.strokeWidth = 0
        card.setCardBackgroundColor(
            SettingsLook.colorOf(activity, LookR.attr.settingsLookSearchColor, Color.TRANSPARENT))
        val ripple = activity.getColor(
            com.android.settingslib.widget.theme.R.color.settingslib_preference_ripple_color)
        field.background = RippleDrawable(
            ColorStateList.valueOf(ripple), null, ColorDrawable(Color.WHITE))
        field.minimumHeight = height
        val padding = (SEARCH_PADDING_DP * resources.displayMetrics.density).toInt()
        field.setPaddingRelative(padding, 0, padding, 0)
        activity.requireViewById<TextView>(R.id.search_bar_title).setTextColor(
            SettingsLook.colorOf(activity, LookR.attr.settingsLookSecondaryTextColor, Color.GRAY))
    }

    private fun moveSearchToBottom(appBar: AppBarLayout) {
        val page = activity.requireViewById<CoordinatorLayout>(R.id.settings_homepage_container)
        appBar.removeView(searchContainer)
        page.addView(
            searchContainer,
            CoordinatorLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { gravity = Gravity.BOTTOM })
        // The last row scrolls above the field.
        activity.requireViewById<View>(R.id.homepage_container).updatePadding(
            bottom = SettingsLook.sizeOf(activity, LookR.attr.settingsLookSearchHeight, 0) +
                2 * resources.getDimensionPixelSize(R.dimen.search_bar_container_top_padding))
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
        // With the search field at the bottom, something still has to cover the status bar.
        title.visibility = if (hasTitle || isSearchAtBottom) View.VISIBLE else View.GONE
        title.isTitleEnabled = hasTitle
        title.updateLayoutParams { height = topInset + large }
        title.requireViewById<View>(R.id.homepage_look_toolbar).apply {
            visibility = if (hasTitle) View.VISIBLE else View.GONE
            updateLayoutParams<ViewGroup.MarginLayoutParams> { topMargin = topInset }
        }
        val gap = resources.getDimensionPixelSize(R.dimen.search_bar_container_top_padding)
        searchContainer.updatePadding(
            top = when {
                isSearchAtBottom -> 0
                hasTitle -> gap / 2
                else -> gap + topInset
            })
    }

    /** Draws the title on the [color] of the page, which two panes have another one of. */
    fun setBackgroundColor(@ColorInt color: Int) {
        title.setBackgroundColor(color)
        title.setContentScrimColor(color)
        searchContainer.setBackgroundColor(if (isSearchAtBottom) Color.TRANSPARENT else color)
    }

    companion object {
        private const val SEARCH_PADDING_DP = 14

        /** Changes the page of [activity], or returns null with the stock look. */
        @JvmStatic
        fun install(activity: Activity): HomepageLookHeader? =
            if (SettingsLook.of(activity) == SettingsLook.STOCK) null
            else HomepageLookHeader(activity)
    }
}
