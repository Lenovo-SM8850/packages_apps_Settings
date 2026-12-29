/*
 * Copyright (C) 2026 The Android Open Source Project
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

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyInt;

import android.content.ContentResolver;
import android.content.Context;
import android.platform.test.annotations.DisableFlags;
import android.platform.test.annotations.EnableFlags;
import android.platform.test.flag.junit.SetFlagsRule;
import android.provider.Settings;

import androidx.test.core.app.ApplicationProvider;

import com.android.internal.widget.LockPatternUtils;
import com.android.settings.core.BasePreferenceController;
import com.android.settings.testutils.FakeFeatureFactory;
import com.android.settingslib.flags.Flags;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;
import org.robolectric.RobolectricTestRunner;

@RunWith(RobolectricTestRunner.class)
public class LockscreenTileAccessPreferenceControllerTest {

    @Rule
    public final MockitoRule mMockitoRule = MockitoJUnit.rule();
    @Rule
    public final SetFlagsRule mSetFlagsRule = new SetFlagsRule();
    @Mock
    private LockPatternUtils mLockPatternUtils;

    private static final String SETTING_KEY = Settings.Secure.QS_TILES_DISALLOW_LOCKED;
    private static final String TILE_KEY = Settings.Secure.QSTILE_REQUIRES_UNLOCKING;
    private Context mContext;
    private ContentResolver mContentResolver;
    private LockscreenTileAccessPreferenceController mController;


    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);

        mContext = spy(ApplicationProvider.getApplicationContext());
        mContentResolver = spy(mContext.getContentResolver());
        when(mContext.getContentResolver()).thenReturn(mContentResolver);

        when(mLockPatternUtils.isSecure(anyInt())).thenReturn(true);
        FakeFeatureFactory featureFactory = FakeFeatureFactory.setupForTest();
        when(featureFactory.securityFeatureProvider.getLockPatternUtils(mContext))
                .thenReturn(mLockPatternUtils);

        mController = new LockscreenTileAccessPreferenceController(mContext, SETTING_KEY);
    }

    private void putSettings(String tile, String global) {
        Settings.Secure.putString(mContentResolver, TILE_KEY, tile);
        Settings.Secure.putString(mContentResolver, SETTING_KEY, global);
    }

    private void assertSettings(int value) {
        assertThat(Settings.Secure.getInt(mContentResolver, TILE_KEY, -1)).isEqualTo(value);
        assertThat(Settings.Secure.getInt(mContentResolver, SETTING_KEY, -1)).isEqualTo(value);
    }

    @EnableFlags(Flags.FLAG_QS_GLOBAL_LOCK)
    @Test
    public void isChecked_whenBothUnset_isFalse() {
        putSettings(null, null);

        assertThat(mController.isChecked()).isFalse();
    }

    @Test
    public void isChecked_whenBothOff_isFalse() {
        putSettings("0", "0");

        assertThat(mController.isChecked()).isFalse();
    }

    @EnableFlags(Flags.FLAG_QS_GLOBAL_LOCK)
    @Test
    public void isChecked_whenOnlyTileSettingOn_isFalse() {
        putSettings("1", "0");

        assertThat(mController.isChecked()).isFalse();
    }

    @DisableFlags(Flags.FLAG_QS_GLOBAL_LOCK)
    @Test
    public void isChecked_withoutGlobalLock_followsTileSetting() {
        putSettings("1", "0");
        assertThat(mController.isChecked()).isTrue();

        putSettings("0", "1");
        assertThat(mController.isChecked()).isFalse();
    }

    @Test
    public void isChecked_whenOnlyGlobalLockOn_isFalse() {
        putSettings("0", "1");

        assertThat(mController.isChecked()).isFalse();
    }

    @Test
    public void isChecked_whenBothOn_isTrue() {
        putSettings("1", "1");

        assertThat(mController.isChecked()).isTrue();
    }

    @Test
    public void setChecked_false_turnsBothOff() {
        putSettings("1", "1");

        mController.setChecked(false);

        assertSettings(0);
        assertThat(mController.isChecked()).isFalse();
    }

    @Test
    public void setChecked_false_bySecondaryUser_keepsLockOfSystemUser() {
        putSettings("1", "1");
        when(mContext.getUserId()).thenReturn(10);

        mController.setChecked(false);

        assertThat(Settings.Secure.getInt(mContentResolver, TILE_KEY, -1)).isEqualTo(1);
        assertThat(Settings.Secure.getInt(mContentResolver, SETTING_KEY, -1)).isEqualTo(0);
        assertThat(mController.isChecked()).isFalse();
    }

    @Test
    public void setChecked_true_turnsBothOn() {
        putSettings("0", "0");

        mController.setChecked(true);

        assertSettings(1);
    }

    @DisableFlags(Flags.FLAG_QS_GLOBAL_LOCK)
    @Test
    public void availability_whenGlobalLockFlagDisabled_isStillAvailable() {
        assertThat(mController.getAvailabilityStatus())
                .isEqualTo(BasePreferenceController.AVAILABLE);
    }

    @EnableFlags(Flags.FLAG_QS_GLOBAL_LOCK)
    @Test
    public void availability_whenUserIsNotSecure_disabledDependent() {
        when(mLockPatternUtils.isSecure(anyInt())).thenReturn(false);

        assertThat(mController.getAvailabilityStatus())
                .isEqualTo(BasePreferenceController.DISABLED_DEPENDENT_SETTING);
    }

    @EnableFlags(Flags.FLAG_QS_GLOBAL_LOCK)
    @Test
    public void availability_whenUserIsSecure_isAvailable() {
        // is secure by default
        assertThat(mController.getAvailabilityStatus())
                .isEqualTo(BasePreferenceController.AVAILABLE);
    }
}
