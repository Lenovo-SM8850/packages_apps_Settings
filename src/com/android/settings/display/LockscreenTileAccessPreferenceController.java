/*
 * Copyright (C) 2021 The Android Open Source Project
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

package com.android.settings.display;

import static com.android.settingslib.flags.Flags.qsGlobalLock;

import android.content.ContentResolver;
import android.content.Context;
import android.os.UserHandle;
import android.provider.Settings;

import androidx.preference.Preference;

import com.android.internal.widget.LockPatternUtils;
import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;
import com.android.settings.overlay.FeatureFactory;

/**
 * Preference for requiring unlock before sensitive Quick Settings tiles work on the lock screen.
 *
 * <p>SystemUI reads two settings: QSTILE_REQUIRES_UNLOCKING from its own (system) user and
 * QS_TILES_DISALLOW_LOCKED from the current user, each for tiles of its own. The switch is on
 * only if both are, so that it never promises a lock that some tiles do not have.
 *
 * Note that ControlsTrivialPrivacyPreferenceController depends on the preferenceKey
 * of this controller.
 */
public class LockscreenTileAccessPreferenceController extends TogglePreferenceController {

    public LockscreenTileAccessPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public boolean isChecked() {
        final ContentResolver resolver = mContext.getContentResolver();
        return Settings.Secure.getIntForUser(resolver, Settings.Secure.QSTILE_REQUIRES_UNLOCKING,
                1, UserHandle.USER_SYSTEM) == 1
                && (!qsGlobalLock() || Settings.Secure.getInt(resolver,
                        Settings.Secure.QS_TILES_DISALLOW_LOCKED, 0) != 0);
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        if (!isChecked && isLockedBySystemUser()) {
            return false;
        }
        final ContentResolver resolver = mContext.getContentResolver();
        final int value = isChecked ? 1 : 0;
        boolean written = Settings.Secure.putInt(resolver,
                Settings.Secure.QS_TILES_DISALLOW_LOCKED, value);
        // The other lock belongs to the system user: nobody else may open it.
        if (isChecked || mContext.getUserId() == UserHandle.USER_SYSTEM) {
            written &= Settings.Secure.putIntForUser(resolver,
                    Settings.Secure.QSTILE_REQUIRES_UNLOCKING, value, UserHandle.USER_SYSTEM);
        }
        return written;
    }

    @Override
    public int getAvailabilityStatus() {
        // hide if lockscreen isn't secure for this user
        return isSecure() && !isLockedBySystemUser() ? AVAILABLE : DISABLED_DEPENDENT_SETTING;
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        preference.setEnabled(getAvailabilityStatus() != DISABLED_DEPENDENT_SETTING);
        refreshSummary(preference);
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return R.string.menu_key_display;
    }

    // Without the global lock only the system user's lock counts, which no other user may open.
    private boolean isLockedBySystemUser() {
        return !qsGlobalLock() && mContext.getUserId() != UserHandle.USER_SYSTEM && isChecked();
    }

    private boolean isSecure() {
        final LockPatternUtils utils = FeatureFactory.getFeatureFactory()
                .getSecurityFeatureProvider()
                .getLockPatternUtils(mContext);
        final int userId = UserHandle.myUserId();
        return utils.isSecure(userId);
    }
}
