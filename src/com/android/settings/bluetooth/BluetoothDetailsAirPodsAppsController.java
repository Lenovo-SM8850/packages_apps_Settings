/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.bluetooth;

import android.content.Context;
import android.os.ParcelUuid;

import androidx.fragment.app.FragmentManager;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceScreen;

import com.android.settingslib.bluetooth.CachedBluetoothDevice;
import com.android.settingslib.core.lifecycle.Lifecycle;

/** Controller for the card that points AirPods users to open-source control apps. */
public class BluetoothDetailsAirPodsAppsController extends BluetoothDetailsController
        implements Preference.OnPreferenceClickListener {
    private static final String KEY_AIRPODS_CONTROL_APPS = "airpods_control_apps";

    // Accessory protocol service that AirPods advertise.
    private static final ParcelUuid AIRPODS_ACCESSORY_UUID =
            ParcelUuid.fromString("74ec2172-0bad-4d01-8f77-997b2be0722a");

    private Preference mPreference;

    public BluetoothDetailsAirPodsAppsController(
            Context context,
            PreferenceFragmentCompat fragment,
            CachedBluetoothDevice device,
            Lifecycle lifecycle) {
        super(context, fragment, device, lifecycle);
    }

    @Override
    public boolean isAvailable() {
        final ParcelUuid[] uuids = mCachedDevice.getDevice().getUuids();
        if (uuids == null) {
            return false;
        }
        for (ParcelUuid uuid : uuids) {
            if (AIRPODS_ACCESSORY_UUID.equals(uuid)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String getPreferenceKey() {
        return KEY_AIRPODS_CONTROL_APPS;
    }

    @Override
    protected void init(PreferenceScreen screen) {
        mPreference = screen.findPreference(KEY_AIRPODS_CONTROL_APPS);
        if (mPreference == null) {
            return;
        }
        mPreference.setOnPreferenceClickListener(this);
        refresh();
    }

    @Override
    protected void refresh() {
        if (mPreference != null) {
            mPreference.setVisible(isAvailable());
        }
    }

    @Override
    public boolean onPreferenceClick(Preference preference) {
        final FragmentManager manager = mFragment.getFragmentManager();
        if (manager != null && !manager.isStateSaved()
                && manager.findFragmentByTag(AirPodsAppsDialogFragment.TAG) == null) {
            new AirPodsAppsDialogFragment().show(manager, AirPodsAppsDialogFragment.TAG);
        }
        return true;
    }
}
