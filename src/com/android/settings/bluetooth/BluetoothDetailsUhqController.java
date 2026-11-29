/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.bluetooth;

import android.bluetooth.BluetoothA2dp;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothCodecConfig;
import android.bluetooth.BluetoothCodecStatus;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothLeAudio;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceScreen;
import androidx.preference.SwitchPreferenceCompat;
import androidx.preference.TwoStatePreference;

import com.android.settings.R;
import com.android.settingslib.bluetooth.A2dpProfile;
import com.android.settingslib.bluetooth.CachedBluetoothDevice;
import com.android.settingslib.bluetooth.LocalBluetoothManager;
import com.android.settingslib.core.lifecycle.Lifecycle;
import com.android.settingslib.utils.ThreadUtils;

/** Controller for the ultra high quality (UHQ) switch of a connected SSC headset. */
public class BluetoothDetailsUhqController extends BluetoothDetailsController
        implements Preference.OnPreferenceChangeListener {
    private static final String TAG = "BluetoothDetailsUhqController";

    private static final String KEY_BT_AUDIO_DEVICE_TYPE_GROUP =
            "bluetooth_audio_device_type_group";
    private static final String KEY_BT_AUDIO_CODEC_UHQ = "bluetooth_audio_codec_uhq";

    /** Value of codec specific 1 that asks SSC for its 96 kHz mode. */
    private static final long SSC_UHQ_ON = 2001L;
    /** Value of codec specific 1 that returns SSC to its default mode. */
    private static final long SSC_UHQ_OFF = 2000L;

    private final LocalBluetoothManager mManager;

    @VisibleForTesting PreferenceGroup mContainer;
    @Nullable private TwoStatePreference mPreference;

    private boolean mSupported;
    private boolean mRequestInFlight;
    private int mRefreshGeneration;

    private final BroadcastReceiver mReceiver =
            new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    refresh();
                }
            };

    public BluetoothDetailsUhqController(
            Context context,
            PreferenceFragmentCompat fragment,
            LocalBluetoothManager manager,
            CachedBluetoothDevice device,
            Lifecycle lifecycle) {
        super(context, fragment, device, lifecycle);
        mManager = manager;
    }

    @Override
    public boolean isAvailable() {
        return mSupported;
    }

    @Override
    public String getPreferenceKey() {
        return KEY_BT_AUDIO_CODEC_UHQ;
    }

    @Override
    public void onResume() {
        super.onResume();
        IntentFilter filter = new IntentFilter(BluetoothA2dp.ACTION_CODEC_CONFIG_CHANGED);
        filter.addAction(BluetoothA2dp.ACTION_ACTIVE_DEVICE_CHANGED);
        filter.addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED);
        filter.addAction(BluetoothLeAudio.ACTION_LE_AUDIO_CONNECTION_STATE_CHANGED);
        filter.addAction(BluetoothLeAudio.ACTION_LE_AUDIO_ACTIVE_DEVICE_CHANGED);
        filter.addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
        mContext.registerReceiver(mReceiver, filter);
    }

    @Override
    public void onPause() {
        super.onPause();
        mContext.unregisterReceiver(mReceiver);
    }

    @Override
    protected void init(PreferenceScreen screen) {
        mContainer = screen.findPreference(KEY_BT_AUDIO_DEVICE_TYPE_GROUP);
        if (mContainer != null && mPreference == null) {
            SwitchPreferenceCompat preference = new SwitchPreferenceCompat(mContainer.getContext());
            preference.setKey(KEY_BT_AUDIO_CODEC_UHQ);
            preference.setTitle(R.string.bluetooth_details_audio_codec_uhq);
            preference.setSummary(R.string.bluetooth_details_audio_codec_uhq_summary);
            preference.setPersistent(false);
            preference.setVisible(false);
            preference.setOnPreferenceChangeListener(this);
            mContainer.addPreference(preference);
            mPreference = preference;
        }
        refresh();
    }

    @Override
    protected void refresh() {
        if (mPreference == null) {
            return;
        }
        final int generation = ++mRefreshGeneration;
        ThreadUtils.postOnBackgroundThread(() -> {
            final BluetoothCodecStatus status = getSscStatus();
            final boolean supported = status != null && getUhqCapability(status) != null;
            final BluetoothCodecConfig current = status == null ? null : status.getCodecConfig();
            final boolean checked = supported && current != null
                    && current.getCodecSpecific1() == SSC_UHQ_ON;
            mContext.getMainExecutor().execute(() -> {
                if (generation == mRefreshGeneration) {
                    updatePreference(supported, checked);
                }
            });
        });
    }

    private void updatePreference(boolean supported, boolean checked) {
        mSupported = supported;
        if (mPreference == null) {
            return;
        }
        mPreference.setVisible(supported);
        mPreference.setChecked(supported && checked);
        mPreference.setEnabled(supported && !mRequestInFlight);
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (!KEY_BT_AUDIO_CODEC_UHQ.equals(preference.getKey())
                || !(newValue instanceof Boolean) || mRequestInFlight) {
            return false;
        }
        final boolean enabled = (Boolean) newValue;
        mRequestInFlight = true;
        preference.setEnabled(false);
        ThreadUtils.postOnBackgroundThread(() -> {
            try {
                setUhq(enabled);
            } finally {
                mContext.getMainExecutor().execute(() -> {
                    mRequestInFlight = false;
                    refresh();
                });
            }
        });
        // Only the negotiated codec status changes the switch.
        return false;
    }

    private void setUhq(boolean enabled) {
        final A2dpProfile a2dpProfile = mManager.getProfileManager().getA2dpProfile();
        final BluetoothCodecStatus status = getSscStatus();
        final BluetoothCodecConfig capability = status == null ? null : getUhqCapability(status);
        if (a2dpProfile == null || capability == null) {
            Log.w(TAG, "setUhq: SSC UHQ is not available");
            return;
        }
        Log.d(TAG, "setUhq: " + enabled);
        a2dpProfile.setCodecConfigPreference(
                mCachedDevice.getDevice(),
                new BluetoothCodecConfig.Builder()
                        .setExtendedCodecType(capability.getExtendedCodecType())
                        .setCodecPriority(BluetoothCodecConfig.CODEC_PRIORITY_HIGHEST)
                        .setChannelMode(BluetoothCodecConfig.CHANNEL_MODE_STEREO)
                        .setSampleRate(enabled
                                ? BluetoothCodecConfig.SAMPLE_RATE_96000
                                : BluetoothCodecConfig.SAMPLE_RATE_NONE)
                        .setBitsPerSample(enabled
                                ? BluetoothCodecConfig.BITS_PER_SAMPLE_32
                                : BluetoothCodecConfig.BITS_PER_SAMPLE_NONE)
                        .setCodecSpecific1(enabled ? SSC_UHQ_ON : SSC_UHQ_OFF)
                        .build());
    }

    /**
     * The codec status while the bonded device streams A2DP with SSC, or null when the device is
     * not connected, is blocked, or plays over LE Audio.
     */
    @Nullable
    private BluetoothCodecStatus getSscStatus() {
        final A2dpProfile a2dpProfile = mManager.getProfileManager().getA2dpProfile();
        final BluetoothDevice device = mCachedDevice.getDevice();
        if (a2dpProfile == null
                || device == null
                || device.getBondState() != BluetoothDevice.BOND_BONDED
                || a2dpProfile.getConnectionStatus(device) != BluetoothProfile.STATE_CONNECTED
                || a2dpProfile.getConnectionPolicy(device)
                        == BluetoothProfile.CONNECTION_POLICY_FORBIDDEN) {
            return null;
        }
        final BluetoothManager bluetoothManager = mContext.getSystemService(BluetoothManager.class);
        final BluetoothAdapter adapter =
                bluetoothManager == null ? null : bluetoothManager.getAdapter();
        if (adapter == null
                || adapter.getActiveDevices(BluetoothProfile.LE_AUDIO).contains(device)) {
            return null;
        }
        final BluetoothCodecStatus status = a2dpProfile.getCodecStatus(device);
        final BluetoothCodecConfig current = status == null ? null : status.getCodecConfig();
        return BluetoothDetailsCodecController.isSsc(current) ? status : null;
    }

    /** The selectable SSC configuration that offers 96 kHz, or null. */
    @Nullable
    private static BluetoothCodecConfig getUhqCapability(BluetoothCodecStatus status) {
        for (BluetoothCodecConfig config : status.getCodecsSelectableCapabilities()) {
            if (BluetoothDetailsCodecController.isSsc(config)
                    && (config.getSampleRate() & BluetoothCodecConfig.SAMPLE_RATE_96000) != 0) {
                return config;
            }
        }
        return null;
    }
}
