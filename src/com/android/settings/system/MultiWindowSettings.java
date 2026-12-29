/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.system;

import android.app.settings.SettingsEnums;
import android.content.Context;

import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.display.AppHandlePreferenceController;
import com.android.settings.overlay.FeatureFactory;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.drawer.DashboardCategory;
import com.android.settingslib.search.SearchIndexable;

/** The window handle and the apps that add their own window settings to this page. */
@SearchIndexable
public class MultiWindowSettings extends DashboardFragment {

    public static final String CATEGORY = "com.android.settings.category.ia.multi_window";

    private static final String TAG = "MultiWindowSettings";

    /** False when there is neither a window handle nor an app such as the Sidebar to set up. */
    static boolean hasContent(Context context) {
        if (new AppHandlePreferenceController(context, "app_handle_mode").isAvailable()) {
            return true;
        }
        final DashboardCategory category = FeatureFactory.getFeatureFactory()
                .getDashboardFeatureProvider().getTilesForCategory(CATEGORY);
        return category != null && !category.getTiles().isEmpty();
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.SETTINGS_SYSTEM_CATEGORY;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.multi_window_settings;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.multi_window_settings) {
                @Override
                protected boolean isPageSearchEnabled(Context context) {
                    return hasContent(context);
                }
            };
}
