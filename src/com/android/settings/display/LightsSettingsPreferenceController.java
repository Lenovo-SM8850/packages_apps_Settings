/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.display;

import android.content.Context;
import android.content.pm.ResolveInfo;
import android.text.TextUtils;

import androidx.preference.Preference;

import com.android.settings.core.BasePreferenceController;

/** Entry of {@link LightsSettings} or of the page the device has instead. */
public class LightsSettingsPreferenceController extends BasePreferenceController {

    public LightsSettingsPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return LightsSettings.hasContent(mContext) ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public CharSequence getSummary() {
        final ResolveInfo page = LightsSettings.getDevicePage(mContext);
        return page == null ? super.getSummary() : page.loadLabel(mContext.getPackageManager());
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        final ResolveInfo page = TextUtils.equals(preference.getKey(), getPreferenceKey())
                ? LightsSettings.getDevicePage(mContext) : null;
        if (page == null) {
            return super.handlePreferenceTreeClick(preference);
        }
        preference.getContext().startActivity(LightsSettings.getIntent(page));
        return true;
    }
}
