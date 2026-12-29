/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.applications.appcompat;

import static com.android.settings.core.BasePreferenceController.AVAILABLE;
import static com.android.settings.core.BasePreferenceController.CONDITIONALLY_UNAVAILABLE;

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;

import android.content.Context;
import android.content.res.Resources;

import androidx.test.core.app.ApplicationProvider;

import com.android.internal.R;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;

@RunWith(RobolectricTestRunner.class)
@Config(shadows = UserAspectRatioAppsPreferenceControllerTest.ShadowUserAspectRatioManager.class)
public class UserAspectRatioAppsPreferenceControllerTest {

    private UserAspectRatioAppsPreferenceController mController;

    @Before
    public void setUp() {
        final Context context = spy((Context) ApplicationProvider.getApplicationContext());
        final Resources resources = spy(context.getResources());
        doReturn(resources).when(context).getResources();
        doReturn(true).when(resources)
                .getBoolean(R.bool.config_appCompatUserAppAspectRatioSettingsIsEnabled);
        mController = new UserAspectRatioAppsPreferenceController(context, "aspect_ratio_apps");
    }

    @Test
    public void getAvailabilityStatus_711dp_available() {
        // Large screens ignore orientation requests.
        ShadowUserAspectRatioManager.sApplied = true;

        assertThat(mController.getAvailabilityStatus()).isEqualTo(AVAILABLE);
    }

    @Test
    public void getAvailabilityStatus_360dp_unavailable() {
        ShadowUserAspectRatioManager.sApplied = false;

        assertThat(mController.getAvailabilityStatus()).isEqualTo(CONDITIONALLY_UNAVAILABLE);
    }

    /** Stands in for the window manager, which Robolectric does not provide. */
    @Implements(UserAspectRatioManager.class)
    public static class ShadowUserAspectRatioManager {
        static boolean sApplied = true;

        @Implementation
        protected static boolean isAppliedByWindowManager() {
            return sApplied;
        }
    }
}
