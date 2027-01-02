// SPDX-License-Identifier: Apache-2.0

package com.android.settings.bluetooth;

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.bluetooth.BluetoothA2dp;
import android.bluetooth.BluetoothCodecConfig;
import android.bluetooth.BluetoothCodecStatus;
import android.bluetooth.BluetoothCodecType;
import android.bluetooth.BluetoothCsipSetCoordinator;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.content.Intent;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;

import com.android.settings.testutils.FakeFeatureFactory;
import com.android.settings.testutils.shadow.ShadowBluetoothDevice;
import com.android.settings.testutils.shadow.ShadowThreadUtils;
import com.android.settingslib.bluetooth.A2dpProfile;
import com.android.settingslib.bluetooth.CachedBluetoothDevice;
import com.android.settingslib.core.lifecycle.Lifecycle;
import com.android.settingslib.bluetooth.LeAudioProfile;
import com.android.settingslib.bluetooth.LocalBluetoothManager;
import com.android.settingslib.bluetooth.LocalBluetoothProfileManager;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

import java.util.List;
import java.util.function.Consumer;

@RunWith(RobolectricTestRunner.class)
@Config(shadows = {ShadowBluetoothDevice.class, ShadowThreadUtils.class})
public class BluetoothDetailsCodecControllerTest {
    private static final long SBC_ID = 0x00L;
    private static final long AAC_ID = 0x02L;
    private static final long SSC_ID = 0x0103_0075_ffL;

    @Mock private LocalBluetoothManager mLocalManager;
    @Mock private LocalBluetoothProfileManager mProfileManager;
    @Mock private A2dpProfile mA2dpProfile;
    @Mock private LeAudioProfile mLeAudioProfile;

    private BluetoothCodecConfig mSbc;
    private BluetoothCodecConfig mAac;
    private BluetoothCodecConfig mSsc;
    private PreferenceCategory mAudioGroup;
    private BluetoothDetailsCodecController mController;
    private BluetoothDetailsProfilesController mProfilesController;

    @Mock private BluetoothDeviceDetailsFragment mFragment;
    @Mock private CachedBluetoothDevice mCachedDevice;
    @Mock private Lifecycle mLifecycle;
    @Mock private BluetoothDevice mDevice;
    private Context mContext;
    private PreferenceManager mPreferenceManager;
    private PreferenceScreen mScreen;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mContext = RuntimeEnvironment.getApplication();
        mPreferenceManager = new PreferenceManager(mContext);
        mScreen = mPreferenceManager.createPreferenceScreen(mContext);
        FakeFeatureFactory.setupForTest();
        when(mCachedDevice.getDevice()).thenReturn(mDevice);
        when(mCachedDevice.isConnected()).thenReturn(true);
        mSbc = codec(SBC_ID, "SBC", true);
        mAac = codec(AAC_ID, "AAC", false);
        mSsc = codec(SSC_ID, "SSC", false);

        when(mLocalManager.getProfileManager()).thenReturn(mProfileManager);
        when(mProfileManager.getA2dpProfile()).thenReturn(mA2dpProfile);
        when(mProfileManager.getLeAudioProfile()).thenReturn(mLeAudioProfile);
        when(mProfileManager.getProfileByName("LE_AUDIO")).thenReturn(mLeAudioProfile);
        when(mA2dpProfile.toString()).thenReturn("A2DP");
        when(mA2dpProfile.isProfileReady()).thenReturn(true);
        when(mA2dpProfile.isEnabled(mDevice)).thenReturn(true);
        when(mA2dpProfile.getConnectionStatus(mDevice))
                .thenReturn(BluetoothProfile.STATE_CONNECTED);
        when(mLeAudioProfile.toString()).thenReturn("LE_AUDIO");
        when(mLeAudioProfile.isProfileReady()).thenReturn(true);
        when(mLeAudioProfile.getNameResource(any()))
                .thenReturn(com.android.settingslib.R.string.bluetooth_profile_le_audio);
        when(mCachedDevice.getGroupId())
                .thenReturn(BluetoothCsipSetCoordinator.GROUP_ID_INVALID);
        when(mCachedDevice.getUiAccessibleProfiles())
                .thenReturn(List.of(mA2dpProfile, mLeAudioProfile));
        setCodecs(mSsc, mSbc, mAac, mSsc);

        mPreferenceManager.setPreferences(mScreen);
        mAudioGroup = new PreferenceCategory(mContext);
        mAudioGroup.setKey("bluetooth_audio_device_type_group");
        mScreen.addPreference(mAudioGroup);
        PreferenceCategory profilesGroup = new PreferenceCategory(mContext);
        profilesGroup.setKey("bluetooth_profiles");
        mScreen.addPreference(profilesGroup);

        mController =
                new BluetoothDetailsCodecController(
                        mContext, mFragment, mLocalManager, mCachedDevice, mLifecycle);
        mProfilesController =
                new BluetoothDetailsProfilesController(
                        mContext, mFragment, mLocalManager, mCachedDevice, mLifecycle);
        doAnswer(
                        invocation -> {
                            Class<?> type = invocation.getArgument(0);
                            Consumer<Object> action = invocation.getArgument(1);
                            action.accept(
                                    type == BluetoothDetailsCodecController.class
                                            ? mController
                                            : mProfilesController);
                            return null;
                        })
                .when(mFragment)
                .getController(any(), any());
    }

    private static BluetoothCodecConfig codec(long id, String name, boolean mandatory) {
        BluetoothCodecType type = mock(BluetoothCodecType.class);
        when(type.getCodecId()).thenReturn(id);
        when(type.getCodecName()).thenReturn(name);
        BluetoothCodecConfig config = mock(BluetoothCodecConfig.class);
        when(config.getExtendedCodecType()).thenReturn(type);
        when(config.isMandatoryCodec()).thenReturn(mandatory);
        return config;
    }

    private void setCodecs(BluetoothCodecConfig current, BluetoothCodecConfig... selectable) {
        BluetoothCodecStatus status =
                new BluetoothCodecStatus.Builder()
                        .setCodecConfig(current)
                        .setCodecsSelectableCapabilities(List.of(selectable))
                        .build();
        when(mA2dpProfile.getCodecStatus(mDevice)).thenReturn(status);
    }

    private void showPage() {
        mController.displayPreference(mScreen);
        mProfilesController.displayPreference(mScreen);
        mScreen.onAttached();
        mController.onResume();
        mProfilesController.onResume();
        ShadowLooper.idleMainLooper();
    }

    private void refreshProfiles() {
        mProfilesController.refresh();
        ShadowLooper.idleMainLooper();
    }

    private Preference getLeAudioToggle() {
        return mScreen.findPreference("LE_AUDIO");
    }

    private ListPreference getPicker() {
        return mController.getCodecPreference();
    }

    @Test
    public void softwareCodec_requiresActiveSscOrAacEld() {
        assertThat(BluetoothDetailsCodecController.usesSoftwareA2dpCodec(mA2dpProfile, mDevice))
                .isTrue();
        BluetoothCodecConfig eld = codec(0x8001_004c_ffL, "AAC-ELD", false);
        setCodecs(eld, mSbc, eld);
        assertThat(BluetoothDetailsCodecController.usesSoftwareA2dpCodec(mA2dpProfile, mDevice))
                .isTrue();
        setCodecs(mAac, mSbc, mAac);
        assertThat(BluetoothDetailsCodecController.usesSoftwareA2dpCodec(mA2dpProfile, mDevice))
                .isFalse();
        setCodecs(mSsc, mSbc, mSsc);
        when(mA2dpProfile.getConnectionStatus(mDevice))
                .thenReturn(BluetoothProfile.STATE_DISCONNECTED);
        assertThat(BluetoothDetailsCodecController.usesSoftwareA2dpCodec(mA2dpProfile, mDevice))
                .isFalse();
    }

    @Test
    public void sscWithOtherCodecSelectable_hidesLeAudioToggle() {
        showPage();

        assertThat(getPicker().isShown()).isTrue();
        assertThat(getPicker().isEnabled()).isTrue();
        assertThat(getLeAudioToggle().isVisible()).isFalse();
    }

    @Test
    public void otherCodecInUse_showsLeAudioToggle() {
        setCodecs(mAac, mSbc, mAac, mSsc);
        showPage();

        assertThat(getLeAudioToggle().isVisible()).isTrue();
    }

    @Test
    public void codecBroadcast_updatesLeAudioToggle() {
        showPage();
        assertThat(getLeAudioToggle().isVisible()).isFalse();

        setCodecs(mAac, mSbc, mAac, mSsc);
        mContext.sendBroadcast(new Intent(BluetoothA2dp.ACTION_CODEC_CONFIG_CHANGED));
        ShadowLooper.idleMainLooper();

        assertThat(getLeAudioToggle().isVisible()).isTrue();
        assertThat(getPicker().getSummary().toString()).isEqualTo("AAC");
    }

    @Test
    public void profilesRefreshedBeforePicker_usesCurrentCodecChoices() {
        setCodecs(mSsc, mSsc);
        showPage();
        assertThat(getLeAudioToggle().isVisible()).isTrue();

        // Only the profile list is refreshed; the picker still lists SSC alone.
        setCodecs(mSsc, mSbc, mSsc);
        refreshProfiles();
        assertThat(getLeAudioToggle().isVisible()).isFalse();

        setCodecs(mSsc, mSsc);
        refreshProfiles();
        assertThat(getLeAudioToggle().isVisible()).isTrue();
    }

    @Test
    public void onlySscSelectable_showsLeAudioToggle() {
        setCodecs(mSsc, mSsc);
        showPage();

        assertThat(getPicker().isEnabled()).isTrue();
        assertThat(getLeAudioToggle().isVisible()).isTrue();
    }

    @Test
    public void noCodecSelectable_showsLeAudioToggle() {
        setCodecs(mSsc);
        showPage();

        assertThat(getPicker().isEnabled()).isFalse();
        assertThat(getLeAudioToggle().isVisible()).isTrue();
    }

    @Test
    public void staleOrMissingCodecStatus_showsLeAudioToggle() {
        when(mA2dpProfile.getConnectionStatus(mDevice))
                .thenReturn(BluetoothProfile.STATE_DISCONNECTED);
        showPage();
        assertThat(getLeAudioToggle().isVisible()).isTrue();

        when(mA2dpProfile.getConnectionStatus(mDevice))
                .thenReturn(BluetoothProfile.STATE_CONNECTED);
        when(mA2dpProfile.getCodecStatus(mDevice)).thenReturn(null);
        refreshProfiles();
        assertThat(getLeAudioToggle().isVisible()).isTrue();
    }

    @Test
    public void pickerMovedToInvisibleCategory_showsLeAudioToggleUntilItReturns() {
        showPage();
        PreferenceCategory invisible = new PreferenceCategory(mContext);
        invisible.setKey("invisible");
        invisible.setVisible(false);
        mScreen.addPreference(invisible);

        mScreen.removePreference(mAudioGroup);
        invisible.addPreference(mAudioGroup);
        ShadowLooper.idleMainLooper();
        assertThat(getPicker().isVisible()).isTrue();
        assertThat(getLeAudioToggle().isVisible()).isTrue();

        invisible.removePreference(mAudioGroup);
        mScreen.addPreference(mAudioGroup);
        ShadowLooper.idleMainLooper();
        assertThat(getLeAudioToggle().isVisible()).isFalse();
    }

    @Test
    public void pickerGroupDetached_showsLeAudioToggle() {
        showPage();

        mScreen.removePreference(mAudioGroup);
        ShadowLooper.idleMainLooper();

        assertThat(getLeAudioToggle().isVisible()).isTrue();
    }

    @Test
    public void pickerMissing_showsLeAudioToggle() {
        showPage();

        mAudioGroup.removeAll();
        ShadowLooper.idleMainLooper();

        assertThat(getLeAudioToggle().isVisible()).isTrue();
    }

    @Test
    public void pickerDisabledOrNotSelectable_showsLeAudioToggle() {
        showPage();

        mAudioGroup.setEnabled(false);
        refreshProfiles();
        assertThat(getPicker().isEnabled()).isFalse();
        assertThat(getLeAudioToggle().isVisible()).isTrue();

        mAudioGroup.setEnabled(true);
        getPicker().setSelectable(false);
        refreshProfiles();
        assertThat(getLeAudioToggle().isVisible()).isTrue();
    }

    @Test
    public void leAudioOn_showsDisabledLc3ThenRestoresCodec() {
        setCodecs(mAac, mSbc, mAac, mSsc);
        when(mLeAudioProfile.isEnabled(mDevice)).thenReturn(true);
        when(mA2dpProfile.isEnabled(mDevice)).thenReturn(false);
        showPage();

        assertThat(getPicker().isVisible()).isTrue();
        assertThat(getPicker().isEnabled()).isFalse();
        assertThat(getPicker().getSummary().toString()).isEqualTo("LC3");
        assertThat(getLeAudioToggle().isVisible()).isTrue();

        when(mLeAudioProfile.isEnabled(mDevice)).thenReturn(false);
        when(mA2dpProfile.isEnabled(mDevice)).thenReturn(true);
        mController.refresh();

        assertThat(getPicker().isEnabled()).isTrue();
        assertThat(getPicker().getValue()).isEqualTo(Long.toString(AAC_ID));
        assertThat(getPicker().getSummary().toString()).isEqualTo("AAC");
    }

    @Test
    public void leAudioToggleClicked_refreshesPicker() {
        setCodecs(mAac, mSbc, mAac, mSsc);
        showPage();
        assertThat(getPicker().getSummary().toString()).isEqualTo("AAC");

        when(mLeAudioProfile.isEnabled(mDevice)).thenReturn(true);
        getLeAudioToggle().performClick();

        assertThat(getPicker().getSummary().toString()).isEqualTo("LC3");
    }

    @Test
    public void leAudioOn_ignoresCodecSelection() {
        showPage();
        when(mLeAudioProfile.isEnabled(mDevice)).thenReturn(true);

        assertThat(getPicker().callChangeListener(Long.toString(AAC_ID))).isFalse();

        verify(mA2dpProfile, never()).setCodecConfigPreference(any(), any());
        assertThat(getPicker().isEnabled()).isFalse();
    }

    @Test
    public void a2dpOff_hidesPickerButKeepsAudioDeviceTypeGroup() {
        when(mA2dpProfile.isEnabled(mDevice)).thenReturn(false);
        showPage();

        assertThat(getPicker().isVisible()).isFalse();
        assertThat(mAudioGroup.isVisible()).isTrue();
    }

    @Test
    public void mandatoryCodecSelected_turnsHdAudioOff() {
        when(mA2dpProfile.supportsHighQualityAudio(mDevice)).thenReturn(true);
        when(mA2dpProfile.isHighQualityAudioEnabled(mDevice)).thenReturn(true);
        showPage();

        getPicker().callChangeListener(Long.toString(SBC_ID));

        verify(mA2dpProfile).setHighQualityAudioEnabled(mDevice, false);
        verifyCodecRequested(mSbc);
    }

    @Test
    public void optionalCodecSelected_turnsHdAudioOn() {
        when(mA2dpProfile.supportsHighQualityAudio(mDevice)).thenReturn(true);
        when(mA2dpProfile.isHighQualityAudioEnabled(mDevice)).thenReturn(false);
        showPage();

        getPicker().callChangeListener(Long.toString(AAC_ID));

        verify(mA2dpProfile).setHighQualityAudioEnabled(mDevice, true);
        verifyCodecRequested(mAac);
    }

    @Test
    public void hdAudioInStepOrUnsupported_isLeftAlone() {
        when(mA2dpProfile.supportsHighQualityAudio(mDevice)).thenReturn(true);
        when(mA2dpProfile.isHighQualityAudioEnabled(mDevice)).thenReturn(true);
        showPage();
        getPicker().callChangeListener(Long.toString(AAC_ID));

        when(mA2dpProfile.supportsHighQualityAudio(mDevice)).thenReturn(false);
        getPicker().callChangeListener(Long.toString(SBC_ID));

        verify(mA2dpProfile, never()).setHighQualityAudioEnabled(any(), anyBoolean());
    }

    private void verifyCodecRequested(BluetoothCodecConfig expected) {
        ArgumentCaptor<BluetoothCodecConfig> captor =
                ArgumentCaptor.forClass(BluetoothCodecConfig.class);
        verify(mA2dpProfile).setCodecConfigPreference(eq(mDevice), captor.capture());
        assertThat(captor.getValue().getExtendedCodecType())
                .isEqualTo(expected.getExtendedCodecType());
    }
}
