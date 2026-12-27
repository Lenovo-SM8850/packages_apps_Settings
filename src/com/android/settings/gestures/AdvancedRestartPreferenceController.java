/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.gestures;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;
import com.android.settingslib.core.lifecycle.LifecycleObserver;
import com.android.settingslib.core.lifecycle.events.OnStart;
import com.android.settingslib.core.lifecycle.events.OnStop;

import lineageos.providers.LineageSettings;

/**
 * Advanced restart options of the power menu. The redesigned and the classic menu keep their own
 * setting, so the switch reads and writes the one of the menu in use.
 */
public class AdvancedRestartPreferenceController extends TogglePreferenceController
        implements LifecycleObserver, OnStart, OnStop {

    private static final String REDESIGNED_MENU = "global_actions_use_compose_dialog";
    private static final String REDESIGNED_MENU_ADVANCED_RESTART = "advanced_reboot";
    private static final String KEY_ADVANCED_RESTART_LOCKED = "advanced_reboot_secured";

    private final ContentObserver mMenuObserver =
            new ContentObserver(new Handler(Looper.getMainLooper())) {
                @Override
                public void onChange(boolean selfChange) {
                    if (mPreference != null) {
                        updateState(mPreference);
                    }
                }
            };

    private Preference mPreference;
    private Preference mLockedPreference;

    public AdvancedRestartPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mPreference = screen.findPreference(getPreferenceKey());
        mLockedPreference = screen.findPreference(KEY_ADVANCED_RESTART_LOCKED);
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (mLockedPreference != null) {
            // The redesigned menu never offers advanced restart while the device is locked.
            mLockedPreference.setEnabled(!isRedesignedMenu());
        }
    }

    @Override
    public boolean isChecked() {
        final ContentResolver resolver = mContext.getContentResolver();
        return isRedesignedMenu()
                ? Settings.Secure.getInt(resolver, REDESIGNED_MENU_ADVANCED_RESTART, 0) == 1
                : LineageSettings.Secure.getInt(
                        resolver, LineageSettings.Secure.ADVANCED_REBOOT, 1) == 1;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        final ContentResolver resolver = mContext.getContentResolver();
        final int value = isChecked ? 1 : 0;
        return isRedesignedMenu()
                ? Settings.Secure.putInt(resolver, REDESIGNED_MENU_ADVANCED_RESTART, value)
                : LineageSettings.Secure.putInt(
                        resolver, LineageSettings.Secure.ADVANCED_REBOOT, value);
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return R.string.menu_key_system;
    }

    @Override
    public void onStart() {
        mContext.getContentResolver().registerContentObserver(
                Settings.Secure.getUriFor(REDESIGNED_MENU), false, mMenuObserver);
    }

    @Override
    public void onStop() {
        mContext.getContentResolver().unregisterContentObserver(mMenuObserver);
    }

    private boolean isRedesignedMenu() {
        return Settings.Secure.getInt(mContext.getContentResolver(), REDESIGNED_MENU, 0) == 1;
    }
}
