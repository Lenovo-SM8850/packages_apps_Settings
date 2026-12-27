/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.display;

import android.content.Context;

import com.android.settings.core.BasePreferenceController;
import com.android.wm.shell.shared.desktopmode.DesktopState;

public class AppHandlePreferenceController extends BasePreferenceController {

    public AppHandlePreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return DesktopState.getInstance(mContext).canEnterDesktopModeOrShowAppHandle()
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }
}
