/*
 * Copyright (C) 2022 The Android Open Source Project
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

import static android.media.Spatializer.SPATIALIZER_IMMERSIVE_LEVEL_NONE;

import android.app.settings.SettingsEnums;
import android.bluetooth.BluetoothA2dp;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.media.AudioAttributes;
import android.media.AudioDeviceAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioSystem;
import android.media.Spatializer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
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
import com.android.settings.overlay.FeatureFactory;
import com.android.settingslib.bluetooth.A2dpProfile;
import com.android.settingslib.bluetooth.BluetoothUtils;
import com.android.settingslib.bluetooth.CachedBluetoothDevice;
import com.android.settingslib.bluetooth.LocalBluetoothProfile;
import com.android.settingslib.core.lifecycle.Lifecycle;
import com.android.settingslib.flags.Flags;
import com.android.settingslib.utils.ThreadUtils;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The controller of the Spatial audio setting in the bluetooth detail settings.
 */
public class BluetoothDetailsSpatialAudioController extends BluetoothDetailsController
        implements Preference.OnPreferenceClickListener {

    private static final String TAG = "BluetoothSpatialAudioController";
    private static final String KEY_SPATIAL_AUDIO_GROUP = "spatial_audio_group";
    private static final String KEY_SPATIAL_AUDIO = "spatial_audio";
    private static final String KEY_HEAD_TRACKING = "head_tracking";
    private static final Uri BUDS_SPATIAL_URI =
            Uri.parse("content://com.android.bluetooth.bthelper.buds.spatial");

    private static final AudioAttributes MEDIA_ATTRIBUTES = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .build();
    private static final AudioFormat MULTICHANNEL_MEDIA_FORMAT = new AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(48000)
            .setChannelMask(AudioFormat.CHANNEL_OUT_5POINT1)
            .build();

    private final AudioManager mAudioManager;
    private final Spatializer mSpatializer;
    private final Spatializer.OnHeadTrackerAvailableListener mTrackerListener =
            (spatializer, available) -> refresh();
    private final ContentObserver mBudsStateObserver =
            new ContentObserver(new Handler(Looper.getMainLooper())) {
                @Override
                public void onChange(boolean selfChange) {
                    refresh();
                }
            };
    @Nullable private Bundle mBudsState;
    private boolean mObservingBudsState;
    private boolean mSendingBudsRequest;
    private boolean mHasOutputProfile = true;
    private int mRefreshGeneration;

    @VisibleForTesting
    PreferenceGroup mProfilesContainer;
    @VisibleForTesting @Nullable AudioDeviceAttributes mAudioDevice = null;

    AtomicBoolean mHasHeadTracker = new AtomicBoolean(false);
    AtomicBoolean mInitialRefresh = new AtomicBoolean(true);

    private final BroadcastReceiver mCodecReceiver =
            new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    refresh();
                }
            };

    public BluetoothDetailsSpatialAudioController(
            Context context,
            PreferenceFragmentCompat fragment,
            CachedBluetoothDevice device,
            Lifecycle lifecycle) {
        super(context, fragment, device, lifecycle);
        mAudioManager = context.getSystemService(AudioManager.class);
        mSpatializer = FeatureFactory.getFeatureFactory().getBluetoothFeatureProvider()
                .getSpatializer(context);
    }

    @Override
    public boolean isAvailable() {
        return mSpatializer.getImmersiveAudioLevel() != SPATIALIZER_IMMERSIVE_LEVEL_NONE;
    }

    @Override
    public void onResume() {
        mSpatializer.addOnHeadTrackerAvailableListener(mContext.getMainExecutor(), mTrackerListener);
        try {
            mContext.getContentResolver().registerContentObserver(
                    BUDS_SPATIAL_URI, false, mBudsStateObserver);
            mObservingBudsState = true;
        } catch (IllegalArgumentException | SecurityException e) {
            Log.d(TAG, "Buds spatial audio provider unavailable", e);
        }
        super.onResume();
        IntentFilter filter = new IntentFilter(BluetoothA2dp.ACTION_CODEC_CONFIG_CHANGED);
        filter.addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED);
        mContext.registerReceiver(mCodecReceiver, filter);
    }

    @Override
    public void onPause() {
        super.onPause();
        mSpatializer.removeOnHeadTrackerAvailableListener(mTrackerListener);
        mContext.unregisterReceiver(mCodecReceiver);
        if (mObservingBudsState) {
            mContext.getContentResolver().unregisterContentObserver(mBudsStateObserver);
            mObservingBudsState = false;
        }
    }

    private boolean usesSoftwareA2dpCodec() {
        for (LocalBluetoothProfile profile : mCachedDevice.getProfiles()) {
            if (profile instanceof A2dpProfile) {
                return BluetoothDetailsCodecController.usesSoftwareA2dpCodec(
                        (A2dpProfile) profile, mCachedDevice.getDevice());
            }
        }
        return false;
    }

    @Override
    public boolean onPreferenceClick(Preference preference) {
        TwoStatePreference switchPreference = (TwoStatePreference) preference;
        String key = switchPreference.getKey();
        if (TextUtils.equals(key, KEY_SPATIAL_AUDIO)) {
            mMetricsFeatureProvider.action(
                    mContext,
                    SettingsEnums.ACTION_BLUETOOTH_DEVICE_DETAILS_SPATIAL_AUDIO_TOGGLE_CLICKED,
                    switchPreference.isChecked());
            if (mBudsState != null) {
                requestBudsState(false, switchPreference.isChecked());
            } else {
                updateSpatializerEnabled(switchPreference.isChecked());
                refresh();
            }
            return true;
        } else if (TextUtils.equals(key, KEY_HEAD_TRACKING)) {
            mMetricsFeatureProvider.action(
                    mContext,
                    SettingsEnums.ACTION_BLUETOOTH_DEVICE_DETAILS_HEAD_TRACKING_TOGGLE_CLICKED,
                    switchPreference.isChecked());
            if (mBudsState != null) {
                requestBudsState(true, switchPreference.isChecked());
            } else {
                updateSpatializerHeadTracking(switchPreference.isChecked());
            }
            return true;
        } else {
            Log.w(TAG, "invalid key name.");
            return false;
        }
    }

    @Nullable
    private Bundle callBudsProvider(String method, @Nullable Bundle extras) {
        try {
            return mContext.getContentResolver().call(
                    BUDS_SPATIAL_URI, method, mCachedDevice.getAddress(), extras);
        } catch (IllegalArgumentException | SecurityException e) {
            return null;
        }
    }

    private void requestBudsState(boolean tracking, boolean enabled) {
        if (mSendingBudsRequest || !mBudsState.getBoolean("ready")
                || (tracking && !mBudsState.getBoolean("spatial"))) {
            refreshUi();
            return;
        }
        mSendingBudsRequest = true;
        refreshUi();
        final Bundle extras = new Bundle();
        extras.putBoolean("enabled", enabled);
        ThreadUtils.postOnBackgroundThread(() -> {
            callBudsProvider(tracking ? "setTracking" : "setSpatial", extras);
            mContext.getMainExecutor().execute(() -> {
                mSendingBudsRequest = false;
                refresh();
            });
        });
    }

    private void updateSpatializerEnabled(boolean enabled)  {
        if (mAudioDevice == null) {
            Log.w(TAG, "cannot update spatializer enabled for null audio device.");
            return;
        }
        if (enabled) {
            mSpatializer.addCompatibleAudioDevice(mAudioDevice);
        } else {
            mSpatializer.removeCompatibleAudioDevice(mAudioDevice);
        }
    }

    private void updateSpatializerHeadTracking(boolean enabled)  {
        if (mAudioDevice == null) {
            Log.w(TAG, "cannot update spatializer head tracking for null audio device.");
            return;
        }
        mSpatializer.setHeadTrackerEnabled(enabled, mAudioDevice);
    }

    @Override
    public String getPreferenceKey() {
        return KEY_SPATIAL_AUDIO_GROUP;
    }

    @Override
    protected void init(PreferenceScreen screen) {
        mProfilesContainer = screen.findPreference(getPreferenceKey());
        refresh();
    }

    @Override
    protected void refresh() {
        if (Flags.enableDeterminingSpatialAudioAttributesByProfile()) {
            getAvailableDeviceByProfileState();
        } else {
            if (mAudioDevice == null) {
                getAvailableDevice();
            }
        }
        final int generation = ++mRefreshGeneration;
        final AudioDeviceAttributes audioDevice = mAudioDevice;
        ThreadUtils.postOnBackgroundThread(() -> {
            final Bundle budsState = callBudsProvider("getState", null);
            final boolean hasOutputProfile = !usesSoftwareA2dpCodec()
                    || (audioDevice != null
                            && AudioSystem.canBeSpatialized(MEDIA_ATTRIBUTES,
                                    MULTICHANNEL_MEDIA_FORMAT,
                                    new AudioDeviceAttributes[] {audioDevice}));
            final boolean hasHeadTracker = budsState != null
                    || (audioDevice != null && mSpatializer.hasHeadTracker(audioDevice));
            mContext.getMainExecutor().execute(() -> {
                if (generation == mRefreshGeneration) {
                    mBudsState = budsState;
                    mHasOutputProfile = hasOutputProfile;
                    mHasHeadTracker.set(hasHeadTracker);
                    refreshUi();
                }
            });
        });
    }

    private void refreshUi() {
        if (mProfilesContainer == null) {
            return;
        }
        TwoStatePreference spatialAudioPref = mProfilesContainer.findPreference(KEY_SPATIAL_AUDIO);
        if (mBudsState == null && !mHasOutputProfile) {
            removeSpatialAudioPreferences(spatialAudioPref);
            return;
        }
        if (mBudsState == null && (mAudioDevice == null
                || !mSpatializer.isAvailableForDevice(mAudioDevice))) {
            removeSpatialAudioPreferences(spatialAudioPref);
            mAudioDevice = null;
            return;
        }
        if (spatialAudioPref == null) {
            spatialAudioPref = createSpatialAudioPreference(mProfilesContainer.getContext());
            mProfilesContainer.addPreference(spatialAudioPref);
        }

        refreshSpatialAudioEnabled(spatialAudioPref);
    }

    private void removeSpatialAudioPreferences(@Nullable TwoStatePreference spatialAudioPref) {
        if (spatialAudioPref != null) {
            mProfilesContainer.removePreference(spatialAudioPref);
        }
        final TwoStatePreference headTrackingPref =
                mProfilesContainer.findPreference(KEY_HEAD_TRACKING);
        if (headTrackingPref != null) {
            mProfilesContainer.removePreference(headTrackingPref);
        }
    }

    private void refreshSpatialAudioEnabled(
            TwoStatePreference spatialAudioPref) {
        boolean isSpatialAudioOn = mBudsState != null ? mBudsState.getBoolean("spatial")
                : mSpatializer.getCompatibleAudioDevices().contains(mAudioDevice);
        Log.d(TAG, "refresh() isSpatialAudioOn : " + isSpatialAudioOn);
        spatialAudioPref.setChecked(isSpatialAudioOn);
        spatialAudioPref.setEnabled(mBudsState == null
                || (mBudsState.getBoolean("ready") && !mSendingBudsRequest));

        TwoStatePreference headTrackingPref = mProfilesContainer.findPreference(KEY_HEAD_TRACKING);
        if (headTrackingPref == null) {
            headTrackingPref = createHeadTrackingPreference(mProfilesContainer.getContext());
            mProfilesContainer.addPreference(headTrackingPref);
        }
        refreshHeadTracking(spatialAudioPref, headTrackingPref);
    }

    private void refreshHeadTracking(TwoStatePreference spatialAudioPref,
            TwoStatePreference headTrackingPref) {
        boolean isHeadTrackingAvailable = spatialAudioPref.isChecked()
                && (mBudsState != null || mHasHeadTracker.get());
        Log.d(TAG, "refresh() has head tracker : " + mHasHeadTracker.get());
        headTrackingPref.setVisible(isHeadTrackingAvailable);
        headTrackingPref.setEnabled(isHeadTrackingAvailable && spatialAudioPref.isEnabled());
        if (mBudsState != null) {
            headTrackingPref.setChecked(mBudsState.getBoolean("tracking"));
        } else if (isHeadTrackingAvailable) {
            headTrackingPref.setChecked(mSpatializer.isHeadTrackerEnabled(mAudioDevice));
        }

        if (mInitialRefresh.compareAndSet(true, false)) {
            // Only triggered when shown for the first time
            mMetricsFeatureProvider.action(
                    mContext,
                    SettingsEnums.ACTION_BLUETOOTH_DEVICE_DETAILS_SPATIAL_AUDIO_TRIGGERED,
                    spatialAudioPref.isChecked());
            if (mHasHeadTracker.get()) {
                mMetricsFeatureProvider.action(
                        mContext,
                        SettingsEnums.ACTION_BLUETOOTH_DEVICE_DETAILS_HEAD_TRACKING_TRIGGERED,
                        headTrackingPref.isChecked());
            }
        }
    }

    @VisibleForTesting
    TwoStatePreference createSpatialAudioPreference(Context context) {
        TwoStatePreference pref = new SwitchPreferenceCompat(context);
        pref.setKey(KEY_SPATIAL_AUDIO);
        pref.setTitle(context.getString(R.string.bluetooth_details_spatial_audio_title));
        pref.setSummary(context.getString(R.string.bluetooth_details_spatial_audio_summary));
        pref.setOnPreferenceClickListener(this);
        return pref;
    }

    @VisibleForTesting
    TwoStatePreference createHeadTrackingPreference(Context context) {
        TwoStatePreference pref = new SwitchPreferenceCompat(context);
        pref.setKey(KEY_HEAD_TRACKING);
        pref.setTitle(context.getString(R.string.bluetooth_details_head_tracking_title));
        pref.setSummary(context.getString(R.string.bluetooth_details_head_tracking_summary));
        pref.setOnPreferenceClickListener(this);
        return pref;
    }

    private void getAvailableDevice() {
        AudioDeviceAttributes a2dpDevice = new AudioDeviceAttributes(
                AudioDeviceAttributes.ROLE_OUTPUT,
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                mCachedDevice.getAddress());
        AudioDeviceAttributes bleHeadsetDevice = new AudioDeviceAttributes(
                AudioDeviceAttributes.ROLE_OUTPUT,
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                mCachedDevice.getAddress());
        AudioDeviceAttributes bleSpeakerDevice = new AudioDeviceAttributes(
                AudioDeviceAttributes.ROLE_OUTPUT,
                AudioDeviceInfo.TYPE_BLE_SPEAKER,
                mCachedDevice.getAddress());
        AudioDeviceAttributes bleBroadcastDevice = new AudioDeviceAttributes(
                AudioDeviceAttributes.ROLE_OUTPUT,
                AudioDeviceInfo.TYPE_BLE_BROADCAST,
                mCachedDevice.getAddress());

        if (mSpatializer.isAvailableForDevice(bleHeadsetDevice)) {
            mAudioDevice = bleHeadsetDevice;
        } else if (mSpatializer.isAvailableForDevice(bleSpeakerDevice)) {
            mAudioDevice = bleSpeakerDevice;
        } else if (mSpatializer.isAvailableForDevice(bleBroadcastDevice)) {
            mAudioDevice = bleBroadcastDevice;
        } else if (mSpatializer.isAvailableForDevice(a2dpDevice)) {
            mAudioDevice = a2dpDevice;
        } else {
            mAudioDevice = null;
        }

        Log.d(TAG, "getAvailableDevice() device : "
                + mCachedDevice.getDevice().getAnonymizedAddress()
                + ", is available : " + (mAudioDevice != null)
                + ", type : " + (mAudioDevice == null ? "no type" : mAudioDevice.getType()));
    }

    private void getAvailableDeviceByProfileState() {
        Log.i(
                TAG,
                "getAvailableDevice() mCachedDevice: "
                        + mCachedDevice
                        + " profiles: "
                        + mCachedDevice.getProfiles());

        AudioDeviceAttributes saDevice =
                BluetoothUtils.getAudioDeviceAttributesForSpatialAudio(
                        mCachedDevice,
                        mAudioManager.getBluetoothAudioDeviceCategory(mCachedDevice.getAddress()));
        if (saDevice != null && mSpatializer.isAvailableForDevice(saDevice)) {
            mAudioDevice = saDevice;
        } else {
            mAudioDevice = null;
        }

        Log.d(
                TAG,
                "getAvailableDevice() device : "
                        + mCachedDevice.getDevice().getAnonymizedAddress()
                        + ", is available : "
                        + (mAudioDevice != null)
                        + ", type : "
                        + (mAudioDevice == null ? "no type" : mAudioDevice.getType()));
    }

    @VisibleForTesting
    void setAvailableDevice(AudioDeviceAttributes audioDevice) {
        mAudioDevice = audioDevice;
    }
}
