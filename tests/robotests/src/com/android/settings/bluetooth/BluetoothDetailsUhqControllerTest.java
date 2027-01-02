// SPDX-License-Identifier: Apache-2.0

package com.android.settings.bluetooth;

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothCodecConfig;
import android.bluetooth.BluetoothCodecStatus;
import android.bluetooth.BluetoothCodecType;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.Context;

import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;
import androidx.preference.TwoStatePreference;

import com.android.settings.testutils.FakeFeatureFactory;
import com.android.settingslib.bluetooth.A2dpProfile;
import com.android.settingslib.bluetooth.CachedBluetoothDevice;
import com.android.settingslib.bluetooth.LocalBluetoothManager;
import com.android.settingslib.bluetooth.LocalBluetoothProfileManager;
import com.android.settingslib.core.lifecycle.Lifecycle;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.LooperMode;
import org.robolectric.shadows.ShadowLooper;

import java.util.ArrayDeque;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@LooperMode(LooperMode.Mode.PAUSED)
public class BluetoothDetailsUhqControllerTest {
    private final ArrayDeque<Runnable> mWork = new ArrayDeque<>();
    private final BluetoothAdapter mAdapter = mock(BluetoothAdapter.class);
    private final BluetoothDevice mDevice = mock(BluetoothDevice.class);
    private final A2dpProfile mProfile = mock(A2dpProfile.class);
    private final BluetoothCodecConfig mCurrent = mock(BluetoothCodecConfig.class);
    private final BluetoothCodecConfig mSelectable = mock(BluetoothCodecConfig.class);
    private final BluetoothCodecType mSsc = mock(BluetoothCodecType.class);
    private BluetoothDetailsUhqController mController;
    private TwoStatePreference mRow;

    @Before
    public void setUp() {
        FakeFeatureFactory.setupForTest();
        Context context = spy(RuntimeEnvironment.application);
        BluetoothManager bluetooth = mock(BluetoothManager.class);
        when(context.getSystemService(BluetoothManager.class)).thenReturn(bluetooth);
        when(bluetooth.getAdapter()).thenReturn(mAdapter);
        when(mAdapter.getActiveDevices(BluetoothProfile.A2DP)).thenReturn(List.of(mDevice));
        when(mAdapter.getActiveDevices(BluetoothProfile.LE_AUDIO)).thenReturn(List.of());
        LocalBluetoothManager manager = mock(LocalBluetoothManager.class);
        LocalBluetoothProfileManager profiles = mock(LocalBluetoothProfileManager.class);
        when(manager.getProfileManager()).thenReturn(profiles);
        when(profiles.getA2dpProfile()).thenReturn(mProfile);
        CachedBluetoothDevice cached = mock(CachedBluetoothDevice.class);
        when(cached.getDevice()).thenReturn(mDevice);
        when(mDevice.getBondState()).thenReturn(BluetoothDevice.BOND_BONDED);
        when(mProfile.getConnectionStatus(mDevice)).thenReturn(BluetoothProfile.STATE_CONNECTED);
        when(mProfile.getConnectionPolicy(mDevice))
                .thenReturn(BluetoothProfile.CONNECTION_POLICY_ALLOWED);
        when(mSsc.getCodecId()).thenReturn(0x0103_0075_ffL);
        when(mCurrent.getExtendedCodecType()).thenReturn(mSsc);
        when(mSelectable.getExtendedCodecType()).thenReturn(mSsc);
        when(mSelectable.getSampleRate()).thenReturn(
                BluetoothCodecConfig.SAMPLE_RATE_48000 | BluetoothCodecConfig.SAMPLE_RATE_96000);
        BluetoothCodecStatus status = new BluetoothCodecStatus.Builder()
                .setCodecConfig(mCurrent)
                .setCodecsSelectableCapabilities(List.of(mSelectable))
                .build();
        when(mProfile.getCodecStatus(mDevice)).thenReturn(status);
        PreferenceScreen screen = new PreferenceManager(context).createPreferenceScreen(context);
        PreferenceCategory group = new PreferenceCategory(context);
        group.setKey("bluetooth_audio_device_type_group");
        screen.addPreference(group);
        mController = new BluetoothDetailsUhqController(context,
                mock(PreferenceFragmentCompat.class), manager, cached, mock(Lifecycle.class),
                mWork::add);
        mController.displayPreference(screen);
        mRow = screen.findPreference("bluetooth_audio_codec_uhq");
        mController.onResume();
    }

    @After
    public void tearDown() {
        mController.onPause();
        drain();
    }

    private void drain() {
        ShadowLooper.idleMainLooper();
        while (!mWork.isEmpty()) {
            assertThat(mWork).hasSize(1);
            mWork.remove().run();
            ShadowLooper.idleMainLooper();
        }
    }

    private void assertUnsupported() {
        mController.refresh();
        drain();
        assertThat(mController.isAvailable()).isFalse();
        assertThat(mRow.isVisible()).isFalse();
        assertThat(mRow.callChangeListener(true)).isFalse();
        assertThat(mWork).isEmpty();
        verify(mProfile, never()).setCodecConfigPreference(any(), any());
    }

    @Test
    public void inactiveClassicDeviceCannotQueueAChange() {
        when(mAdapter.getActiveDevices(BluetoothProfile.A2DP)).thenReturn(List.of());
        assertUnsupported();
    }

    @Test
    public void requiresBondConnectionAndAllowedPolicy() {
        when(mDevice.getBondState()).thenReturn(BluetoothDevice.BOND_NONE);
        assertUnsupported();
        when(mDevice.getBondState()).thenReturn(BluetoothDevice.BOND_BONDED);
        when(mProfile.getConnectionStatus(mDevice)).thenReturn(BluetoothProfile.STATE_DISCONNECTED);
        assertUnsupported();
        when(mProfile.getConnectionStatus(mDevice)).thenReturn(BluetoothProfile.STATE_CONNECTED);
        when(mProfile.getConnectionPolicy(mDevice))
                .thenReturn(BluetoothProfile.CONNECTION_POLICY_FORBIDDEN);
        assertUnsupported();
    }

    @Test
    public void requiresCurrentSscAndSelectableSscWith96kHz() {
        when(mCurrent.getExtendedCodecType()).thenReturn(null);
        assertUnsupported();
        BluetoothCodecType other = mock(BluetoothCodecType.class);
        when(mCurrent.getExtendedCodecType()).thenReturn(other);
        assertUnsupported();
        when(mCurrent.getExtendedCodecType()).thenReturn(mSsc);
        when(mSelectable.getExtendedCodecType()).thenReturn(other);
        assertUnsupported();
        when(mSelectable.getExtendedCodecType()).thenReturn(mSsc);
        when(mSelectable.getSampleRate()).thenReturn(BluetoothCodecConfig.SAMPLE_RATE_48000);
        assertUnsupported();
        when(mProfile.getCodecStatus(mDevice)).thenReturn(null);
        assertUnsupported();
    }

    @Test
    public void requestRechecksActiveLeAndSelectableRate() {
        drain();
        assertThat(mRow.isVisible()).isTrue();
        mRow.callChangeListener(true);
        when(mAdapter.getActiveDevices(BluetoothProfile.LE_AUDIO)).thenReturn(List.of(mDevice));
        drain();
        assertUnsupported();
        when(mAdapter.getActiveDevices(BluetoothProfile.LE_AUDIO)).thenReturn(List.of());
        mController.refresh();
        drain();
        assertThat(mRow.isVisible()).isTrue();
        mRow.callChangeListener(true);
        when(mSelectable.getSampleRate()).thenReturn(BluetoothCodecConfig.SAMPLE_RATE_48000);
        drain();
        assertUnsupported();
    }

    @Test
    public void profileFailure_hidesRow() {
        when(mProfile.getCodecStatus(mDevice)).thenThrow(new SecurityException());
        assertUnsupported();
    }

    @Test
    public void refreshBurst_dropsOldResultAndCoalesces() {
        mWork.remove().run();
        mController.refresh();
        mController.refresh();
        when(mCurrent.getExtendedCodecType()).thenReturn(null);
        drain();
        verify(mProfile, times(2)).getCodecStatus(mDevice);
        assertThat(mRow.isVisible()).isFalse();
    }

    @Test
    public void pause_dropsPostedResultAndQueuedWrite() {
        mWork.remove().run();
        mController.onPause();
        drain();
        assertThat(mRow.isVisible()).isFalse();
        mController.onResume();
        drain();
        assertThat(mRow.isVisible()).isTrue();
        mRow.callChangeListener(true);
        mController.onPause();
        mController.onResume();
        drain();
        verify(mProfile, never()).setCodecConfigPreference(any(), any());
        assertThat(mRow.isEnabled()).isTrue();
    }

    @Test
    public void requestsExactParametersAndFollowsOnlyNegotiatedState() {
        drain();
        assertThat(mRow.isPersistent()).isFalse();
        assertThat(mRow.isVisible()).isTrue();
        assertThat(mRow.callChangeListener(true)).isFalse();
        assertThat(mRow.isEnabled()).isFalse();
        mRow.callChangeListener(false);
        drain();
        assertThat(mRow.isChecked()).isFalse();
        assertThat(mRow.isEnabled()).isTrue();
        when(mCurrent.getCodecSpecific1()).thenReturn(2001L);
        mController.refresh();
        drain();
        assertThat(mRow.isChecked()).isTrue();
        assertThat(mRow.callChangeListener(false)).isFalse();
        drain();
        assertThat(mRow.isChecked()).isTrue();

        ArgumentCaptor<BluetoothCodecConfig> captor =
                ArgumentCaptor.forClass(BluetoothCodecConfig.class);
        verify(mProfile, times(2)).setCodecConfigPreference(eq(mDevice), captor.capture());
        BluetoothCodecConfig on = captor.getAllValues().get(0);
        BluetoothCodecConfig off = captor.getAllValues().get(1);
        for (BluetoothCodecConfig config : captor.getAllValues()) {
            assertThat(config.getExtendedCodecType()).isEqualTo(mSsc);
            assertThat(config.getCodecPriority()).isEqualTo(
                    BluetoothCodecConfig.CODEC_PRIORITY_HIGHEST);
            assertThat(config.getChannelMode()).isEqualTo(BluetoothCodecConfig.CHANNEL_MODE_STEREO);
        }
        assertThat(on.getSampleRate()).isEqualTo(BluetoothCodecConfig.SAMPLE_RATE_96000);
        assertThat(on.getBitsPerSample()).isEqualTo(BluetoothCodecConfig.BITS_PER_SAMPLE_32);
        assertThat(on.getCodecSpecific1()).isEqualTo(2001L);
        assertThat(off.getSampleRate()).isEqualTo(BluetoothCodecConfig.SAMPLE_RATE_NONE);
        assertThat(off.getBitsPerSample()).isEqualTo(BluetoothCodecConfig.BITS_PER_SAMPLE_NONE);
        assertThat(off.getCodecSpecific1()).isEqualTo(2000L);
    }
}
