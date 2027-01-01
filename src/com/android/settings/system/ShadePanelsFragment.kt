/*
 * Copyright (C) 2025 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.system

import android.app.settings.SettingsEnums
import android.content.Context
import android.view.View.LAYOUT_DIRECTION_RTL
import androidx.annotation.VisibleForTesting
import androidx.preference.PreferenceScreen
import androidx.preference.SwitchPreferenceCompat
import com.android.settings.R
import com.android.settings.Utils.isDeviceFoldable
import com.android.settings.search.BaseSearchIndexProvider
import com.android.settings.support.actionbar.HelpResourceProvider
import com.android.settings.system.ShadePanelsPreferenceController.Companion.isDualShadeEnabled
import com.android.settings.system.ShadePanelsPreferenceController.Companion.isFullWidthLandscapeEnabled
import com.android.settings.system.ShadePanelsPreferenceController.Companion.isSwapSidesEnabled
import com.android.settings.system.ShadePanelsPreferenceController.Companion.setDualShadeEnabled
import com.android.settings.system.ShadePanelsPreferenceController.Companion.setFullWidthLandscapeEnabled
import com.android.settings.system.ShadePanelsPreferenceController.Companion.setSwapSidesEnabled
import com.android.settings.utils.CandidateInfoExtra
import com.android.settings.widget.RadioButtonPickerFragment
import com.android.settingslib.search.SearchIndexable
import com.android.settingslib.search.SearchIndexableRaw
import com.android.settingslib.widget.CandidateInfo
import com.android.settingslib.widget.FooterPreference
import com.android.settingslib.widget.IllustrationPreference
import com.android.settingslib.widget.SelectorWithWidgetPreference

/**
 * The preference fragment for the Settings page controlling Notifications & Quick Settings panels,
 * allowing the user to switch between "Dual Shade" and "Single Shade".
 */
@SearchIndexable
class ShadePanelsFragment : RadioButtonPickerFragment(), HelpResourceProvider {

    override fun getPreferenceScreenResId(): Int = R.xml.shade_panels_settings

    // TODO(b/409228328): Add a dedicated Settings enum for Shade Panels in
    //  `stats/enums/app/settings_enums.proto`, and refer to it here.
    override fun getMetricsCategory(): Int = SettingsEnums.PAGE_VISIBLE

    override fun onAttach(context: Context) {
        super.onAttach(context)

        setCategory(R.string.shade_panels_category)
        setIllustrationForSelection(getDefaultKey())
    }

    override fun getCandidates(): List<CandidateInfo> {
        val context = requireContext()
        return listOf(
            // Separate panels option (aka Dual Shade)
            CandidateInfoExtra(
                context.getText(R.string.shade_panels_separate_title),
                getSeparateSummary(context),
                KEY_DUAL_SHADE_PREFERENCE,
                true
            ),
            // Combined panels option (aka Single Shade)
            CandidateInfoExtra(
                context.getText(R.string.shade_panels_combined_title),
                context.getText(R.string.shade_panels_combined_summary),
                KEY_SINGLE_SHADE_PREFERENCE,
                true
            )
        )
    }

    override fun updateCandidates() {
        super.updateCandidates()
        val context = requireContext()
        // The switches go below the option they belong to, in line with its text.
        val group = findPreference<SelectorWithWidgetPreference>(KEY_DUAL_SHADE_PREFERENCE)?.parent
        if (context.contentResolver.isDualShadeEnabled()) {
            group?.addPreference(createSwapSidesPreference(group.context))
        }
        if (isFullWidthLandscapeShown(context)) {
            group?.addPreference(createFullWidthLandscapePreference(group.context))
        }
    }

    override fun addStaticPreferences(screen: PreferenceScreen) {
        val context = requireContext()
        if (isDeviceFoldable(context)) {
            screen.addPreference(
                FooterPreference(context).apply {
                    title = context.getText(R.string.shade_panels_foldables_footer_message)
                }
            )
        }
    }

    private fun createSwapSidesPreference(context: Context) =
        SwitchPreferenceCompat(context).apply {
            key = KEY_SWAP_SIDES_PREFERENCE
            title = context.getText(R.string.shade_panels_swap_sides_title)
            summary = context.getText(R.string.shade_panels_swap_sides_summary)
            order = ORDER_SWAP_SIDES
            isIconSpaceReserved = true
            isPersistent = false
            isChecked = context.contentResolver.isSwapSidesEnabled()
            setOnPreferenceChangeListener { _, value ->
                context.contentResolver.setSwapSidesEnabled(value as Boolean).also {
                    // The illustration and the summary of the separate panels name the sides.
                    setIllustrationForSelection(getDefaultKey())
                    updateShownIllustration()
                    findPreference<SelectorWithWidgetPreference>(KEY_DUAL_SHADE_PREFERENCE)
                        ?.setSummary(getSeparateSummary(context))
                }
            }
        }

    private fun createFullWidthLandscapePreference(context: Context) =
        SwitchPreferenceCompat(context).apply {
            key = KEY_FULL_WIDTH_LANDSCAPE_PREFERENCE
            title = context.getText(R.string.shade_panels_full_width_landscape_title)
            summary = context.getText(R.string.shade_panels_full_width_landscape_summary)
            order = ORDER_FULL_WIDTH_LANDSCAPE
            isIconSpaceReserved = true
            isPersistent = false
            isChecked = context.contentResolver.isFullWidthLandscapeEnabled()
            setOnPreferenceChangeListener { _, value ->
                context.contentResolver.setFullWidthLandscapeEnabled(value as Boolean)
            }
        }

    override fun bindPreferenceExtra(
        pref: SelectorWithWidgetPreference,
        key: String,
        info: CandidateInfo?,
        defaultKey: String,
        systemDefaultKey: String?,
    ) {
        // Bind the summary of each radio button, as it's not included in the basic `CandidateInfo`.
        if (info is CandidateInfoExtra) {
            pref.setSummary(info.loadSummary())
        }
        pref.order = if (key == KEY_DUAL_SHADE_PREFERENCE) ORDER_SEPARATE else ORDER_COMBINED
    }

    /** Retrieve the persisted value. */
    override fun getDefaultKey(): String {
        val contentResolver = requireContext().contentResolver
        return if (contentResolver.isDualShadeEnabled()) {
            KEY_DUAL_SHADE_PREFERENCE
        } else {
            KEY_SINGLE_SHADE_PREFERENCE
        }
    }

    /** Persist the selected value. */
    override fun setDefaultKey(key: String): Boolean {
        val enableDualShade = key == KEY_DUAL_SHADE_PREFERENCE
        return requireContext().contentResolver.setDualShadeEnabled(enableDualShade)
    }

    override fun onSelectionPerformed(success: Boolean) {
        if (success) {
            setIllustrationForSelection(getDefaultKey())
            updateCandidates()
        }
    }

    private fun setIllustrationForSelection(selectedKey: String) {
        setIllustration(getIllustration(selectedKey), IllustrationType.LOTTIE_ANIMATION)
    }

    /** Exchanges the illustration in place, as [setIllustration] is for the next update only. */
    private fun updateShownIllustration() {
        (0 until preferenceScreen.preferenceCount)
            .map { preferenceScreen.getPreference(it) }
            .filterIsInstance<IllustrationPreference>()
            .firstOrNull()
            ?.lottieAnimationResId = getIllustration(getDefaultKey())
    }

    private fun getIllustration(selectedKey: String): Int {
        val configuration = requireContext().getResources().getConfiguration()
        val isRtl = configuration.getLayoutDirection() == LAYOUT_DIRECTION_RTL
        return when (selectedKey) {
            KEY_DUAL_SHADE_PREFERENCE ->
                // The illustrations of the two layout directions mirror each other.
                if (isRtl != requireContext().contentResolver.isSwapSidesEnabled())
                    R.raw.lottie_shade_panels_separate_rtl
                else R.raw.lottie_shade_panels_separate_ltr
            KEY_SINGLE_SHADE_PREFERENCE ->
                if (isRtl) R.raw.lottie_shade_panels_combined_rtl
                else R.raw.lottie_shade_panels_combined_ltr
            else -> 0 // Indicate no specific animation for unknown keys
        }
    }

    companion object {
        @VisibleForTesting
        const val KEY_DUAL_SHADE_PREFERENCE = "dual_shade"
        @VisibleForTesting
        const val KEY_SINGLE_SHADE_PREFERENCE = "single_shade"
        @VisibleForTesting
        const val KEY_FULL_WIDTH_LANDSCAPE_PREFERENCE = "dual_shade_full_width_landscape"

        @VisibleForTesting
        const val KEY_SWAP_SIDES_PREFERENCE = "dual_shade_swap_sides"

        private const val ORDER_SEPARATE = 0
        private const val ORDER_SWAP_SIDES = 1
        private const val ORDER_FULL_WIDTH_LANDSCAPE = 2
        private const val ORDER_COMBINED = 3

        private fun getSeparateSummary(context: Context): CharSequence =
            context.getText(
                if (context.contentResolver.isSwapSidesEnabled()) {
                    R.string.shade_panels_separate_swapped_summary
                } else {
                    R.string.shade_panels_separate_summary
                }
            )

        /** Only separate panels use the setting, and large screens that don't fold ignore it. */
        private fun isFullWidthLandscapeShown(context: Context): Boolean =
            context.contentResolver.isDualShadeEnabled() &&
                (context.resources.configuration.smallestScreenWidthDp <
                    ShadePanelsPreferenceController.MIN_LARGE_SCREEN_WIDTH_DP ||
                    isDeviceFoldable(context))

        // Expose as a static field for the @SearchIndexable annotation processor.
        @JvmField
        val SEARCH_INDEX_DATA_PROVIDER: BaseSearchIndexProvider =
            object : BaseSearchIndexProvider(R.xml.shade_panels_settings) {

                override fun isPageSearchEnabled(context: Context): Boolean =
                    ShadePanelsPreferenceController.isDualShadeAvailable(context)

                override fun getRawDataToIndex(context: Context, enabled: Boolean): List<SearchIndexableRaw> {
                    return listOf(
                        SearchIndexableRaw(context).apply {
                            title = context.getString(R.string.shade_panels_combined_title)
                            summaryOn = context.getString(R.string.shade_panels_combined_summary)
                            key = KEY_SINGLE_SHADE_PREFERENCE
                        },
                    )
                }

                // The switches come and go with the choice of the panels, and the summary of the
                // separate panels names their sides.
                override fun getDynamicRawDataToIndex(
                    context: Context,
                    enabled: Boolean,
                ): List<SearchIndexableRaw> {
                    val rawData = super.getDynamicRawDataToIndex(context, enabled)
                    if (!isPageSearchEnabled(context)) return rawData
                    return rawData + listOfNotNull(
                        SearchIndexableRaw(context).apply {
                            title = context.getString(R.string.shade_panels_separate_title)
                            summaryOn = getSeparateSummary(context).toString()
                            key = KEY_DUAL_SHADE_PREFERENCE
                        },
                        if (context.contentResolver.isDualShadeEnabled()) {
                            SearchIndexableRaw(context).apply {
                                title = context.getString(R.string.shade_panels_swap_sides_title)
                                summaryOn =
                                    context.getString(R.string.shade_panels_swap_sides_summary)
                                key = KEY_SWAP_SIDES_PREFERENCE
                            }
                        } else {
                            null
                        },
                        if (isFullWidthLandscapeShown(context)) {
                            SearchIndexableRaw(context).apply {
                                title = context.getString(
                                    R.string.shade_panels_full_width_landscape_title)
                                summaryOn = context.getString(
                                    R.string.shade_panels_full_width_landscape_summary)
                                key = KEY_FULL_WIDTH_LANDSCAPE_PREFERENCE
                            }
                        } else {
                            null
                        },
                    )
                }
            }
    }
}
