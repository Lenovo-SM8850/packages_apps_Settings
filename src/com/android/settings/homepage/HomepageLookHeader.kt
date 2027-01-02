/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.homepage

import android.app.Activity
import android.content.res.ColorStateList
import android.content.res.Resources
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.graphics.ColorUtils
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
 * The top of the first page in a look: the large title and the search field. While the page
 * scrolls, the field goes away with it (HyperOS), takes the place of the title in the bar, where
 * the rows pass behind it (ColorOS), or floats above the bottom all the time (One UI).
 */
class HomepageLookHeader private constructor(private val activity: Activity) {

    private enum class SearchPlace { PAGE, BAR, BOTTOM }

    private val density = activity.resources.displayMetrics.density
    private val searchPlace =
        SearchPlace.entries[
            SettingsLook.numberOf(activity, LookR.attr.settingsLookSearchPlace, 0f).toInt()]
    // Large text makes the field and its bar higher.
    private val searchHeight =
        SettingsLook.sizeOf(activity, LookR.attr.settingsLookSearchHeight, 0)
            .coerceAtLeast(sp(SEARCH_LINE_SP))
    private val barHeight = dp(BAR_DP).coerceAtLeast(searchHeight + 2 * dp(BAR_SPACE_DP))
    private val page = activity.requireViewById<CoordinatorLayout>(R.id.settings_homepage_container)
    private val content = activity.requireViewById<ViewGroup>(R.id.homepage_container)
    private val search = activity.requireViewById<ViewGroup>(R.id.app_bar_container)
    private val title: CollapsingToolbarLayout
    private var topInset = 0

    /** Of the fade around a field at the bottom. */
    private val fadeHeight = searchHeight + 2 * dp(FLOATING_MARGIN_DP)

    /** Lets the rows fade out behind the search field. */
    private var fade: View? = null

    init {
        val appBar = activity.requireViewById<AppBarLayout>(R.id.app_bar)
        title = activity.layoutInflater
            .inflate(R.layout.homepage_look_header, appBar, false) as CollapsingToolbarLayout
        appBar.removeView(search)
        appBar.addView(title, 0)
        SettingsLookToolbar.applyTo(title, appBar, isFirstPage = true)
        // The stock page reaches below the search field that is above it.
        content.updateLayoutParams<ViewGroup.MarginLayoutParams> { topMargin = 0 }
        search.background = null
        styleSearch()
        when (searchPlace) {
            SearchPlace.PAGE -> placeInPage(appBar)
            SearchPlace.BAR -> placeInBar(appBar)
            SearchPlace.BOTTOM -> placeAtBottom()
        }
        update()
    }

    private fun placeInPage(appBar: AppBarLayout) {
        search.updatePadding(top = dp(PAGE_SEARCH_TOP_DP), bottom = 0)
        content.addView(
            search, 0,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        fade = SettingsLookToolbar.addFadeBelow(appBar)
    }

    /**
     * Puts the field at the lower end of the header. That end is all that is left of the header
     * after scrolling, so the field arrives in the bar without any work of ours. The list begins
     * behind the bar, which is see-through.
     */
    private fun placeInBar(appBar: AppBarLayout) {
        val space = (barHeight - searchHeight) / 2
        search.updatePadding(top = space, bottom = space)
        // After the toolbar, which would take the touches otherwise.
        title.addView(
            search,
            CollapsingToolbarLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, barHeight, Gravity.BOTTOM))
        title.setCollapsedTitleTextColor(Color.TRANSPARENT)
        title.expandedTitleMarginBottom += barHeight - space + dp(TITLE_LIFT_DP)
        content.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            topMargin = -dp(CONTENT_OVERLAP_DP)
        }
        fade = View(activity).also {
            page.addView(
                it, page.indexOfChild(appBar),
                CoordinatorLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0))
        }
    }

    private fun placeAtBottom() {
        // The space around the field is a part of this view, as its shadow needs it.
        val margin = dp(FLOATING_MARGIN_DP)
        search.setPadding(margin, margin, margin, margin)
        search.clipToPadding = false
        search.getChildAt(0).updateLayoutParams { width = ViewGroup.LayoutParams.WRAP_CONTENT }
        search.requireViewById<View>(R.id.search_action_bar).minimumWidth =
            dp(FLOATING_WIDTH_DP)
        fade = View(activity).also {
            page.addView(
                it,
                CoordinatorLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, fadeHeight
                ).apply { gravity = Gravity.BOTTOM })
        }
        page.addView(
            search,
            CoordinatorLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL })
        // The last row scrolls above the field.
        content.updatePadding(bottom = searchHeight + 3 * margin)
    }

    private fun styleSearch() {
        val field = search.requireViewById<View>(R.id.search_action_bar)
        styleSearch(field)
        val card = field.parent as? MaterialCardView ?: return
        card.radius = searchHeight / 2f
        field.minimumHeight = searchHeight
        when (searchPlace) {
            SearchPlace.PAGE -> {}
            SearchPlace.BAR -> blurBehind(card)
            SearchPlace.BOTTOM -> card.cardElevation = FLOATING_ELEVATION_DP * density
        }
    }

    /**
     * Blurs the rows that pass behind [card]. Where the user or Battery Saver turned blurs off,
     * its color is nearly opaque instead.
     */
    private fun blurBehind(card: MaterialCardView) {
        val color =
            SettingsLook.colorOf(activity, LookR.attr.settingsLookSearchColor, Color.TRANSPARENT)
        val pageColor =
            SettingsLook.colorOf(activity, LookR.attr.settingsLookPageColor, Color.WHITE)
        val canBlur =
            activity.getSystemService(WindowManager::class.java)?.isCrossWindowBlurEnabled == true
        if (canBlur) {
            val radius = BLUR_DP * density
            card.clipToOutline = true
            card.setBackdropRenderEffect(
                RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP))
        }
        card.setCardBackgroundColor(
            ColorUtils.setAlphaComponent(
                ColorUtils.compositeColors(color, ColorUtils.setAlphaComponent(pageColor, 0xFF)),
                if (canBlur) GLASS_ALPHA else SOLID_ALPHA))
    }

    /** Keeps the title below the status bar, which is [top] high, and covers the last [bottom]. */
    fun setInsets(top: Int, bottom: Int) {
        topInset = top
        if (searchPlace == SearchPlace.BOTTOM) {
            // Rows are also seen behind the navigation bar, where the page itself does not reach.
            fade?.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                height = fadeHeight + bottom
                bottomMargin = -bottom
            }
        }
        update()
    }

    /** To be called when the size of the page changed. A low page has no large title. */
    fun update() {
        val large = SettingsLook.headerHeightOf(activity)
        val hasTitle = large > 0
        val isSearchInBar = searchPlace == SearchPlace.BAR
        // Without a title it still covers what scrolls below the status bar.
        title.isTitleEnabled = hasTitle
        title.updateLayoutParams {
            height =
                topInset +
                    when {
                        !isSearchInBar -> large
                        hasTitle -> large + barHeight - (barHeight - searchHeight) / 2
                        else -> barHeight
                    }
        }
        title.requireViewById<View>(R.id.homepage_look_toolbar).apply {
            visibility = if (hasTitle || isSearchInBar) View.VISIBLE else View.GONE
            updateLayoutParams<ViewGroup.MarginLayoutParams> {
                topMargin = topInset
                // What is left of the header after scrolling is as high as this.
                if (isSearchInBar) height = barHeight
            }
        }
        if (isSearchInBar) reachBehindBar(topInset + barHeight)
    }

    /**
     * Moves the list up by the [height] of the bar, and its rows down by the same. This is done with
     * the margin, as the behavior of the list takes back a translation.
     */
    private fun reachBehindBar(height: Int) {
        val list = activity.requireViewById<ViewGroup>(R.id.main_content_scrollable_container)
        list.clipToPadding = false
        list.updatePadding(top = height)
        list.updateLayoutParams<ViewGroup.MarginLayoutParams> { topMargin = -height }
        fade?.updateLayoutParams { this.height = height }
    }

    /** Draws the title on the [color] of the page, which two panes have another one of. */
    fun setBackgroundColor(@ColorInt color: Int) {
        search.background = null
        if (searchPlace == SearchPlace.BAR) {
            // The header is see-through, as the rows pass behind it.
            title.background = null
            title.setContentScrim(null)
        } else {
            title.setBackgroundColor(color)
            title.setContentScrimColor(color)
        }
        fade?.background =
            SettingsLookToolbar.fadeOf(color, isUpward = searchPlace == SearchPlace.BOTTOM)
    }

    private fun dp(value: Int): Int = (value * density).toInt()

    private fun sp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP, value.toFloat(), activity.resources.displayMetrics).toInt()

    companion object {
        private const val BAR_DP = 56
        private const val BAR_SPACE_DP = 8
        // The title is further away from the field than from the cards of other pages.
        private const val TITLE_LIFT_DP = 10
        private const val PAGE_SEARCH_TOP_DP = 8
        private const val SEARCH_LINE_SP = 26
        private const val SEARCH_PADDING_DP = 14
        private const val CONTENT_OVERLAP_DP = 6
        private const val FLOATING_WIDTH_DP = 226
        private const val FLOATING_MARGIN_DP = 9
        private const val FLOATING_ELEVATION_DP = 4
        private const val BLUR_DP = 20
        private const val GLASS_ALPHA = 0xB3
        private const val SOLID_ALPHA = 0xF5

        /** Changes the page of [activity], or returns null with the stock look. */
        @JvmStatic
        fun install(activity: Activity): HomepageLookHeader? =
            if (SettingsLook.of(activity) == SettingsLook.STOCK) null
            else HomepageLookHeader(activity)

        /** Gives [theme] of [activity] what a look has only on the first page. */
        @JvmStatic
        fun applyTheme(activity: Activity, theme: Resources.Theme) {
            if (SettingsLook.of(activity) == SettingsLook.ONE_UI) {
                theme.applyStyle(
                    LookR.style.ThemeOverlay_SettingsLook_OneUi_FirstPage, true /* force */)
            }
        }

        /** Draws the search field of search_bar.xml as the look has it, [field] is its inner part. */
        fun styleSearch(field: View) {
            val context = field.context
            if (SettingsLook.of(context) == SettingsLook.STOCK) return
            val card = field.parent as? MaterialCardView ?: return
            val height = SettingsLook.sizeOf(context, LookR.attr.settingsLookSearchHeight, 0)
            card.radius = height / 2f
            card.strokeWidth = context.resources.displayMetrics.density.toInt()
            card.strokeColor =
                SettingsLook.colorOf(
                    context, LookR.attr.settingsLookSearchRimColor, Color.TRANSPARENT)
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
