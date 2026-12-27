/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.core;

import android.content.ContentResolver;
import android.content.Context;
import android.os.SystemProperties;
import android.provider.Settings;

import com.android.settings.R;
import com.android.settingslib.development.SystemPropPoker;

import lineageos.providers.LineageSettings;

/**
 * A switch on a stored setting, with the default the setting's reader uses. Nothing is written
 * until the user flips the switch.
 */
public class SettingSwitchPreferenceController extends TogglePreferenceController {

    private enum Store { SYSTEM, SECURE, GLOBAL, LINEAGE_SECURE, PROPERTY }

    private record Setting(Store store, String name, boolean defaultValue, int menuKey) {}

    private final Setting mSetting;

    public SettingSwitchPreferenceController(Context context, String key) {
        super(context, key);
        mSetting = getSetting(key);
    }

    private static Setting getSetting(String key) {
        return switch (key) {
            case "gesture_shake_gestures_summary", "shake_gestures_enabled" ->
                    new Setting(Store.SYSTEM, "shake_gestures_enabled", false,
                            R.string.menu_key_system);
            case "gesture_status_bar_brightness_summary", "status_bar_brightness_control" ->
                    new Setting(Store.SYSTEM, "status_bar_brightness_control", false,
                            R.string.menu_key_system);
            case "status_bar_brightness_control_lockscreen" ->
                    new Setting(Store.SYSTEM, key, false, R.string.menu_key_system);
            case "advanced_reboot_secured" ->
                    new Setting(Store.LINEAGE_SECURE, key, true, R.string.menu_key_system);
            case "global_actions_use_compose_dialog" ->
                    new Setting(Store.SECURE, key, false, R.string.menu_key_system);
            case "lockscreen_enable_power_menu" ->
                    new Setting(Store.SYSTEM, key, true, R.string.menu_key_system);
            case "screenshot_clipboard_only", "hide_status_bar_in_screenshot" ->
                    new Setting(Store.SYSTEM, key, false, R.string.menu_key_system);
            case "screenshot_shutter_sound" ->
                    new Setting(Store.SYSTEM, key, true, R.string.menu_key_system);
            case "screenshot_flash_enabled" ->
                    new Setting(Store.GLOBAL, key, true, R.string.menu_key_system);
            case "less_boring_heads_up" ->
                    new Setting(Store.SYSTEM, key, false, R.string.menu_key_notifications);
            case "persist.sys.compact_heads_up_notification.always_show" ->
                    new Setting(Store.PROPERTY, key, false, R.string.menu_key_notifications);
            default -> throw new IllegalArgumentException("No setting for " + key);
        };
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public boolean isChecked() {
        final ContentResolver resolver = mContext.getContentResolver();
        final String name = mSetting.name();
        final int fallback = mSetting.defaultValue() ? 1 : 0;
        return switch (mSetting.store()) {
            case SYSTEM -> Settings.System.getInt(resolver, name, fallback) != 0;
            case SECURE -> Settings.Secure.getInt(resolver, name, fallback) != 0;
            case GLOBAL -> Settings.Global.getInt(resolver, name, fallback) != 0;
            case LINEAGE_SECURE ->
                    LineageSettings.Secure.getInt(resolver, name, fallback) != 0;
            case PROPERTY -> SystemProperties.getBoolean(name, mSetting.defaultValue());
        };
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        final ContentResolver resolver = mContext.getContentResolver();
        final String name = mSetting.name();
        final int value = isChecked ? 1 : 0;
        return switch (mSetting.store()) {
            case SYSTEM -> Settings.System.putInt(resolver, name, value);
            case SECURE -> Settings.Secure.putInt(resolver, name, value);
            case GLOBAL -> Settings.Global.putInt(resolver, name, value);
            case LINEAGE_SECURE -> LineageSettings.Secure.putInt(resolver, name, value);
            case PROPERTY -> {
                SystemProperties.set(name, Boolean.toString(isChecked));
                SystemPropPoker.getInstance().poke();
                yield true;
            }
        };
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return mSetting.menuKey();
    }
}
