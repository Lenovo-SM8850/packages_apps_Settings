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

package com.android.settings.bluetooth;

import android.bluetooth.BluetoothA2dp;
import android.bluetooth.BluetoothCodecConfig;
import android.bluetooth.BluetoothCodecStatus;
import android.bluetooth.BluetoothCodecType;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothLeAudio;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settingslib.bluetooth.A2dpProfile;
import com.android.settingslib.bluetooth.CachedBluetoothDevice;
import com.android.settingslib.bluetooth.LeAudioProfile;
import com.android.settingslib.bluetooth.LocalBluetoothManager;
import com.android.settingslib.bluetooth.LocalBluetoothProfile;
import com.android.settingslib.bluetooth.LocalBluetoothProfileManager;
import com.android.settingslib.core.lifecycle.Lifecycle;

import java.util.ArrayList;
import java.util.List;

/** Controller for choosing the A2DP codec a single paired device is played with. */
public class BluetoothDetailsCodecController extends BluetoothDetailsController
        implements Preference.OnPreferenceChangeListener {
    private static final long CODEC_ID_AAC_ELD = 0x8001_004c_ffL;
    private static final long CODEC_ID_SSC = 0x0103_0075_ffL;
    private static final String TAG = "BluetoothDetailsCodecController";

    private static final String KEY_BT_AUDIO_DEVICE_TYPE_GROUP =
            "bluetooth_audio_device_type_group";
    private static final String KEY_BT_AUDIO_CODEC = "bluetooth_audio_codec";

    /** Codec LE Audio streams with; shown instead of the A2DP codec while LE Audio is on. */
    private static final String LE_AUDIO_CODEC_NAME = "LC3";

    private final LocalBluetoothManager mManager;
    private final LocalBluetoothProfileManager mProfileManager;

    @VisibleForTesting PreferenceGroup mCodecContainer;

    private final BroadcastReceiver mCodecConfigReceiver =
            new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    refresh();
                }
            };

    @Nullable private ListPreference mCodecPreference;

    public BluetoothDetailsCodecController(
            Context context,
            PreferenceFragmentCompat fragment,
            LocalBluetoothManager manager,
            CachedBluetoothDevice device,
            Lifecycle lifecycle) {
        super(context, fragment, device, lifecycle);
        mManager = manager;
        mProfileManager = manager.getProfileManager();
    }

    @Override
    public boolean isAvailable() {
        A2dpProfile a2dpProfile = mProfileManager.getA2dpProfile();
        if (a2dpProfile != null && a2dpProfile.isEnabled(mCachedDevice.getDevice())) {
            return true;
        }
        // Turning LE Audio on disables A2DP on a dual-mode device; the selector stays to show LC3.
        return isLeAudioEnabled();
    }

    /**
     * Whether the CSIP group of the device, as the profile list aggregates it, supports both
     * classic A2DP and LE Audio.
     */
    private boolean isDualModeDevice() {
        A2dpProfile a2dpProfile = mProfileManager.getA2dpProfile();
        LeAudioProfile leAudioProfile = mProfileManager.getLeAudioProfile();
        if (a2dpProfile == null || leAudioProfile == null) {
            return false;
        }
        boolean a2dpSupported = false;
        boolean leAudioSupported = false;
        for (CachedBluetoothDevice item :
                Utils.findAllCachedBluetoothDevicesByGroupId(mManager, mCachedDevice)) {
            List<LocalBluetoothProfile> profiles = item.getUiAccessibleProfiles();
            a2dpSupported |= profiles.contains(a2dpProfile);
            leAudioSupported |= profiles.contains(leAudioProfile);
        }
        return a2dpSupported && leAudioSupported;
    }

    /** Whether LE Audio is enabled on a dual-mode device, as the LE Audio toggle shows it. */
    private boolean isLeAudioEnabled() {
        LeAudioProfile leAudioProfile = mProfileManager.getLeAudioProfile();
        if (leAudioProfile == null || !isDualModeDevice()) {
            return false;
        }
        // The LE Audio toggle shows the policy of this device, so the codec selector follows it.
        return leAudioProfile.isEnabled(mCachedDevice.getDevice());
    }

    /**
     * Whether the device has A2DP connected and the codec it uses is SSC. The codec status of a
     * disconnected device is stale, so it does not count.
     */
    static boolean isSscInUse(
            @Nullable A2dpProfile a2dpProfile, @Nullable BluetoothDevice device) {
        return getConnectedCodecId(a2dpProfile, device) == CODEC_ID_SSC;
    }

    static boolean usesSoftwareA2dpCodec(
            @Nullable A2dpProfile a2dpProfile, @Nullable BluetoothDevice device) {
        long codecId = getConnectedCodecId(a2dpProfile, device);
        return codecId == CODEC_ID_SSC || codecId == CODEC_ID_AAC_ELD;
    }

    private static long getConnectedCodecId(
            @Nullable A2dpProfile a2dpProfile, @Nullable BluetoothDevice device) {
        // The codec status of a disconnected device describes its last connection.
        if (a2dpProfile == null
                || device == null
                || a2dpProfile.getConnectionStatus(device) != BluetoothProfile.STATE_CONNECTED) {
            return -1;
        }
        BluetoothCodecStatus codecStatus = a2dpProfile.getCodecStatus(device);
        BluetoothCodecConfig current = codecStatus == null ? null : codecStatus.getCodecConfig();
        BluetoothCodecType type = current == null ? null : current.getExtendedCodecType();
        return type == null ? -1 : type.getCodecId();
    }

    /**
     * Whether the user can pick a codec other than SSC on this page right now: the codec selector
     * is shown and usable, and it lists such a codec that the device still offers.
     */
    static boolean canSelectOtherThanSsc(
            @Nullable PreferenceManager preferenceManager,
            A2dpProfile a2dpProfile,
            BluetoothDevice device) {
        Preference preference =
                preferenceManager == null
                        ? null
                        : preferenceManager.findPreference(KEY_BT_AUDIO_CODEC);
        // isShown() also covers every parent group and a selector that left the page.
        if (!(preference instanceof ListPreference)
                || !preference.isShown()
                || !preference.isEnabled()
                || !preference.isSelectable()) {
            return false;
        }
        BluetoothCodecStatus codecStatus = a2dpProfile.getCodecStatus(device);
        if (codecStatus == null) {
            return false;
        }
        ListPreference codecPreference = (ListPreference) preference;
        for (BluetoothCodecConfig config : codecStatus.getCodecsSelectableCapabilities()) {
            BluetoothCodecType codecType = config.getExtendedCodecType();
            if (codecType != null
                    && !isSsc(config)
                    && codecPreference.findIndexOfValue(Long.toString(codecType.getCodecId()))
                            >= 0) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void onResume() {
        super.onResume();
        IntentFilter filter = new IntentFilter(BluetoothA2dp.ACTION_CODEC_CONFIG_CHANGED);
        filter.addAction(BluetoothA2dp.ACTION_ACTIVE_DEVICE_CHANGED);
        filter.addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED);
        filter.addAction(BluetoothLeAudio.ACTION_LE_AUDIO_CONNECTION_STATE_CHANGED);
        filter.addAction(BluetoothLeAudio.ACTION_LE_AUDIO_ACTIVE_DEVICE_CHANGED);
        mContext.registerReceiver(mCodecConfigReceiver, filter);
    }

    @Override
    public void onPause() {
        super.onPause();
        mContext.unregisterReceiver(mCodecConfigReceiver);
    }

    @Override
    public String getPreferenceKey() {
        return KEY_BT_AUDIO_CODEC;
    }

    @Override
    protected void init(PreferenceScreen screen) {
        mCodecContainer = screen.findPreference(KEY_BT_AUDIO_DEVICE_TYPE_GROUP);
        refresh();
    }

    @Override
    protected void refresh() {
        if (mCodecContainer == null) {
            return;
        }
        if (mCodecPreference == null) {
            mCodecPreference =
                    new ListPreference(mCodecContainer.getContext()) {
                        @Override
                        public void onAttached() {
                            super.onAttached();
                            // The page layout moved this selector in or out of view.
                            refreshProfilesController();
                        }

                        @Override
                        public void onDetached() {
                            super.onDetached();
                            refreshProfilesController();
                        }
                    };
            mCodecPreference.setKey(KEY_BT_AUDIO_CODEC);
            mCodecPreference.setTitle(R.string.bluetooth_details_audio_codec_title);
            mCodecPreference.setDialogTitle(R.string.bluetooth_details_audio_codec_title);
            mCodecPreference.setOnPreferenceChangeListener(this);
            mCodecContainer.addPreference(mCodecPreference);
        }
        mCodecPreference.setVisible(isAvailable());
        updateCodecPreference(mCodecPreference, isLeAudioEnabled());
    }

    /** Refreshes the profile list, whose LE Audio toggle depends on the codec selector. */
    private void refreshProfilesController() {
        if (mFragment instanceof BluetoothDeviceDetailsFragment) {
            ((BluetoothDeviceDetailsFragment) mFragment)
                    .getController(BluetoothDetailsProfilesController.class, c -> c.refresh());
        }
    }

    static boolean isSsc(@Nullable BluetoothCodecConfig config) {
        BluetoothCodecType type = config == null ? null : config.getExtendedCodecType();
        return type != null && type.getCodecId() == CODEC_ID_SSC;
    }

    private void updateCodecPreference(ListPreference codecPreference, boolean leAudioEnabled) {
        if (leAudioEnabled) {
            // The codec can only be changed while LE Audio is off.
            codecPreference.setEnabled(false);
            codecPreference.setSummary(LE_AUDIO_CODEC_NAME);
            return;
        }
        BluetoothCodecStatus codecStatus = getCodecStatus();
        if (codecStatus == null) {
            codecPreference.setEnabled(false);
            codecPreference.setSummary(R.string.bluetooth_details_audio_codec_unavailable);
            return;
        }

        List<CharSequence> names = new ArrayList<>();
        List<CharSequence> ids = new ArrayList<>();
        for (BluetoothCodecConfig config : codecStatus.getCodecsSelectableCapabilities()) {
            BluetoothCodecType codecType = config.getExtendedCodecType();
            if (codecType == null) {
                continue;
            }
            names.add(codecType.getCodecName());
            ids.add(Long.toString(codecType.getCodecId()));
        }
        if (ids.isEmpty()) {
            codecPreference.setEnabled(false);
            codecPreference.setSummary(R.string.bluetooth_details_audio_codec_unavailable);
            return;
        }

        codecPreference.setEntries(names.toArray(new CharSequence[0]));
        codecPreference.setEntryValues(ids.toArray(new CharSequence[0]));
        codecPreference.setEnabled(true);

        BluetoothCodecType current =
                codecStatus.getCodecConfig() == null
                        ? null
                        : codecStatus.getCodecConfig().getExtendedCodecType();
        if (current != null && ids.contains(Long.toString(current.getCodecId()))) {
            codecPreference.setValue(Long.toString(current.getCodecId()));
            codecPreference.setSummary(current.getCodecName());
        } else {
            codecPreference.setSummary(R.string.bluetooth_details_audio_codec_unavailable);
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (isLeAudioEnabled()) {
            // LE Audio was turned on since the preference was last refreshed.
            Log.d(TAG, "onPreferenceChange: ignored, LE Audio is enabled");
            refresh();
            return false;
        }
        if (!(preference instanceof ListPreference) || !(newValue instanceof String)) {
            return false;
        }
        if (!KEY_BT_AUDIO_CODEC.equals(preference.getKey())) {
            return false;
        }
        A2dpProfile a2dpProfile = mProfileManager.getA2dpProfile();
        BluetoothCodecStatus codecStatus = getCodecStatus();
        if (a2dpProfile == null || codecStatus == null) {
            return false;
        }
        long codecId = Long.parseLong((String) newValue);
        for (BluetoothCodecConfig config : codecStatus.getCodecsSelectableCapabilities()) {
            BluetoothCodecType codecType = config.getExtendedCodecType();
            if (codecType == null || codecType.getCodecId() != codecId) {
                continue;
            }
            Log.d(TAG, "onPreferenceChange: selecting " + codecType.getCodecName());
            BluetoothDevice device = mCachedDevice.getDevice();
            // The HD audio switch stores whether optional codecs are used; keep it in step.
            boolean optional = !config.isMandatoryCodec();
            if (a2dpProfile.supportsHighQualityAudio(device)
                    && a2dpProfile.isHighQualityAudioEnabled(device) != optional) {
                a2dpProfile.setHighQualityAudioEnabled(device, optional);
            }
            a2dpProfile.setCodecConfigPreference(
                    device,
                    new BluetoothCodecConfig.Builder()
                            .setExtendedCodecType(codecType)
                            .setCodecPriority(BluetoothCodecConfig.CODEC_PRIORITY_HIGHEST)
                            .build());
            return false;
        }
        Log.e(TAG, "onPreferenceChange: codec " + codecId + " is not selectable");
        return false;
    }

    @Nullable
    private BluetoothCodecStatus getCodecStatus() {
        A2dpProfile a2dpProfile = mProfileManager.getA2dpProfile();
        return a2dpProfile == null ? null : a2dpProfile.getCodecStatus(mCachedDevice.getDevice());
    }

    @VisibleForTesting
    @Nullable
    ListPreference getCodecPreference() {
        return mCodecPreference;
    }
}
