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

import java.util.concurrent.Executor;

/** Controller for the ultra high quality (UHQ) switch of a connected SSC headset. */
public class BluetoothDetailsUhqController extends BluetoothDetailsController
        implements Preference.OnPreferenceChangeListener {
    private static final String KEY_BT_AUDIO_DEVICE_TYPE_GROUP =
            "bluetooth_audio_device_type_group";
    private static final String KEY_BT_AUDIO_CODEC_UHQ = "bluetooth_audio_codec_uhq";

    /** Value of codec specific 1 that asks SSC for its 96 kHz mode. */
    private static final long SSC_UHQ_ON = 2001L;
    /** Value of codec specific 1 that returns SSC to its default mode. */
    private static final long SSC_UHQ_OFF = 2000L;

    private final LocalBluetoothManager mManager;

    @Nullable private TwoStatePreference mPreference;

    private boolean mSupported;
    private boolean mRequestInFlight;
    private final Executor mBackground;
    private volatile int mSession;
    private boolean mListening;
    private boolean mRunning;
    private boolean mRefreshPending;
    @Nullable private Boolean mPendingRequest;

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
        this(context, fragment, manager, device, lifecycle, ThreadUtils::postOnBackgroundThread);
    }

    @VisibleForTesting
    BluetoothDetailsUhqController(Context context, PreferenceFragmentCompat fragment,
            LocalBluetoothManager manager, CachedBluetoothDevice device, Lifecycle lifecycle,
            Executor background) {
        super(context, fragment, device, lifecycle);
        mBackground = background;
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
        if (mListening) {
            return;
        }
        mListening = true;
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
        if (!mListening) {
            return;
        }
        mListening = false;
        mSession++;
        mPendingRequest = null;
        mRefreshPending = false;
        mRequestInFlight = false;
        updatePreference(false, false);
        super.onPause();
        mContext.unregisterReceiver(mReceiver);
    }

    @Override
    protected void init(PreferenceScreen screen) {
        PreferenceGroup container = screen.findPreference(KEY_BT_AUDIO_DEVICE_TYPE_GROUP);
        if (container != null && mPreference == null) {
            SwitchPreferenceCompat preference = new SwitchPreferenceCompat(container.getContext());
            preference.setKey(KEY_BT_AUDIO_CODEC_UHQ);
            preference.setTitle(R.string.bluetooth_details_audio_codec_uhq);
            preference.setSummary(R.string.bluetooth_details_audio_codec_uhq_summary);
            preference.setPersistent(false);
            preference.setVisible(false);
            preference.setOnPreferenceChangeListener(this);
            container.addPreference(preference);
            mPreference = preference;
        }
        refresh();
    }

    @Override
    protected void refresh() {
        if (!mListening || mPreference == null) {
            return;
        }
        if (mRunning) {
            mRefreshPending = true;
            return;
        }
        mRunning = true;
        mRefreshPending = false;
        final int session = mSession;
        final Boolean request = mPendingRequest;
        mPendingRequest = null;
        mBackground.execute(() -> {
            Boolean checked = null;
            try {
                if (request != null && session == mSession) {
                    setUhq(request, session);
                }
                if (session == mSession) {
                    A2dpProfile profile = mManager.getProfileManager().getA2dpProfile();
                    BluetoothCodecStatus status = getSscStatus(profile);
                    if (status != null && getUhqCapability(status) != null) {
                        checked = status.getCodecConfig().getCodecSpecific1() == SSC_UHQ_ON;
                    }
                }
            } catch (RuntimeException e) {
                // The profile or its permissions can disappear during negotiation.
            } finally {
                final Boolean negotiated = checked;
                mContext.getMainExecutor().execute(() -> {
                    mRunning = false;
                    if (mRefreshPending) {
                        refresh();
                    } else if (session == mSession) {
                        mRequestInFlight = false;
                        updatePreference(negotiated != null, Boolean.TRUE.equals(negotiated));
                    }
                });
            }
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
        if (!mListening || !mSupported || preference != mPreference
                || !(newValue instanceof Boolean) || mRequestInFlight) {
            return false;
        }
        mPendingRequest = (Boolean) newValue;
        mRequestInFlight = true;
        preference.setEnabled(false);
        refresh();
        // Only the negotiated codec status changes the switch.
        return false;
    }

    private void setUhq(boolean enabled, int session) {
        final A2dpProfile a2dpProfile = mManager.getProfileManager().getA2dpProfile();
        final BluetoothCodecStatus status = getSscStatus(a2dpProfile);
        final BluetoothCodecConfig capability = status == null ? null : getUhqCapability(status);
        if (a2dpProfile == null || capability == null || session != mSession) {
            return;
        }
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
    private BluetoothCodecStatus getSscStatus(@Nullable A2dpProfile a2dpProfile) {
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
                || !adapter.getActiveDevices(BluetoothProfile.A2DP).contains(device)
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
