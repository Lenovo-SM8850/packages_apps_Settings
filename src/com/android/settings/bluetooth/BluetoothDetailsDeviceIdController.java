/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.bluetooth;

import android.bluetooth.BluetoothDevice;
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
import com.android.settingslib.bluetooth.CachedBluetoothDevice;
import com.android.settingslib.core.lifecycle.Lifecycle;
import com.android.settingslib.utils.ThreadUtils;

/** Controller for the Device ID compatibility switch of a bonded peer. */
public class BluetoothDetailsDeviceIdController extends BluetoothDetailsController
        implements Preference.OnPreferenceChangeListener {
    private static final String TAG = "BluetoothDetailsDeviceIdController";

    private static final String KEY_DEVICE_ID_OVERRIDE_GROUP = "device_id_override_group";
    private static final String KEY_DEVICE_ID_OVERRIDE = "device_id_override";

    @VisibleForTesting PreferenceGroup mContainer;
    @Nullable private TwoStatePreference mPreference;

    private boolean mSupported;
    private boolean mRequestInFlight;
    private int mRefreshGeneration;

    private final BroadcastReceiver mBondReceiver =
            new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    refresh();
                }
            };

    public BluetoothDetailsDeviceIdController(
            Context context,
            PreferenceFragmentCompat fragment,
            CachedBluetoothDevice device,
            Lifecycle lifecycle) {
        super(context, fragment, device, lifecycle);
    }

    @Override
    public boolean isAvailable() {
        return mSupported;
    }

    @Override
    public String getPreferenceKey() {
        return KEY_DEVICE_ID_OVERRIDE;
    }

    @Override
    public void onResume() {
        super.onResume();
        mContext.registerReceiver(mBondReceiver,
                new IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED));
    }

    @Override
    public void onPause() {
        super.onPause();
        mContext.unregisterReceiver(mBondReceiver);
    }

    @Override
    protected void init(PreferenceScreen screen) {
        mContainer = screen.findPreference(KEY_DEVICE_ID_OVERRIDE_GROUP);
        if (mContainer != null && mPreference == null) {
            SwitchPreferenceCompat preference = new SwitchPreferenceCompat(mContainer.getContext());
            preference.setKey(KEY_DEVICE_ID_OVERRIDE);
            preference.setTitle(R.string.device_id_override_title);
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
            final Boolean enabled = readDeviceIdOverride();
            mContext.getMainExecutor().execute(() -> {
                if (generation == mRefreshGeneration) {
                    updatePreference(enabled);
                }
            });
        });
    }

    private void updatePreference(@Nullable Boolean enabled) {
        mSupported = enabled != null;
        if (mPreference == null) {
            return;
        }
        mPreference.setVisible(mSupported);
        mPreference.setChecked(Boolean.TRUE.equals(enabled));
        mPreference.setEnabled(mSupported && !mRequestInFlight);
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (!KEY_DEVICE_ID_OVERRIDE.equals(preference.getKey())
                || !(newValue instanceof Boolean) || mRequestInFlight) {
            return false;
        }
        final boolean enabled = (Boolean) newValue;
        mRequestInFlight = true;
        preference.setEnabled(false);
        ThreadUtils.postOnBackgroundThread(() -> {
            try {
                if (!setDeviceIdOverride(mCachedDevice.getDevice(), enabled)) {
                    Log.w(TAG, "setDeviceIdOverride(" + enabled + ") was not stored");
                }
            } finally {
                mContext.getMainExecutor().execute(() -> {
                    mRequestInFlight = false;
                    refresh();
                });
            }
        });
        // The switch shows what the stack reports once the write has finished.
        return false;
    }

    /** The stack's preference for the bonded peer, or null when it does not apply. */
    @Nullable
    private Boolean readDeviceIdOverride() {
        final BluetoothDevice device = mCachedDevice.getDevice();
        if (device == null || device.getBondState() != BluetoothDevice.BOND_BONDED) {
            return null;
        }
        return getDeviceIdOverride(device);
    }

    // The Bluetooth module keeps these BluetoothDevice methods out of the SDK stubs.
    @Nullable
    private static Boolean getDeviceIdOverride(BluetoothDevice device) {
        try {
            return (Boolean) BluetoothDevice.class.getMethod("getDeviceIdOverride").invoke(device);
        } catch (ReflectiveOperationException | ClassCastException e) {
            Log.w(TAG, "getDeviceIdOverride failed", e);
            return null;
        }
    }

    private static boolean setDeviceIdOverride(BluetoothDevice device, boolean enabled) {
        try {
            return Boolean.TRUE.equals(BluetoothDevice.class
                    .getMethod("setDeviceIdOverride", boolean.class).invoke(device, enabled));
        } catch (ReflectiveOperationException e) {
            Log.w(TAG, "setDeviceIdOverride failed", e);
            return false;
        }
    }
}
