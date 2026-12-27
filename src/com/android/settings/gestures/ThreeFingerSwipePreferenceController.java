/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.gestures;

import android.content.Context;
import android.content.res.Resources;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

import lineageos.providers.LineageSettings;

import org.synkaeon.settings.fragments.miscellaneous.LaunchAppAction;
import org.lineageos.internal.util.DeviceKeysConstants.Action;

import java.util.Arrays;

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
        return getActionSummary(mContext);
    }

    static Action getAction(Context context) {
        return Action.fromSettings(context.getContentResolver(),
                LineageSettings.System.KEY_THREE_FINGERS_SWIPE_ACTION, Action.NOTHING);
    }

    static CharSequence getActionSummary(Context context) {
        final String value = Integer.toString(getAction(context).ordinal());
        if (LaunchAppAction.isLaunchApp(value)) {
            return LaunchAppAction.getSummary(context,
                    LineageSettings.System.KEY_THREE_FINGERS_SWIPE_ACTION);
        }
        final Resources res = context.getResources();
        final int index = Arrays.asList(res.getStringArray(
                R.array.three_fingers_swipe_action_values)).indexOf(value);
        return index < 0 ? null
                : res.getTextArray(R.array.three_fingers_swipe_action_entries)[index];
    }
}
