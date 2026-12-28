/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.gestures;

import android.content.Context;

import com.android.settings.core.BasePreferenceController;

import lineageos.providers.LineageSettings;

import org.synkaeon.settings.fragments.miscellaneous.LaunchAppAction;
import org.lineageos.internal.util.DeviceKeysConstants.Action;

/** Shows the action of the three-finger swipe. */
public class ThreeFingerSwipePreferenceController extends BasePreferenceController {

    public ThreeFingerSwipePreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public CharSequence getSummary() {
        final String setting = LineageSettings.System.KEY_THREE_FINGERS_SWIPE_ACTION;
        return LaunchAppAction.getActionSummary(mContext, setting,
                LaunchAppAction.getAction(mContext, setting, Action.NOTHING));
    }
}
