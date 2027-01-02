/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.bluetooth;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.icu.text.ListFormatter;
import android.os.ParcelUuid;

import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentManager;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settingslib.bluetooth.CachedBluetoothDevice;
import com.android.settingslib.core.lifecycle.Lifecycle;

import java.util.ArrayList;
import java.util.List;

/** Controller for the card that opens installed AirPods control apps or recommends some. */
public class BluetoothDetailsAirPodsAppsController extends BluetoothDetailsController
        implements Preference.OnPreferenceClickListener {
    private static final String KEY_AIRPODS_CONTROL_APPS = "airpods_control_apps";

    // Accessory protocol service that AirPods advertise.
    private static final ParcelUuid AIRPODS_ACCESSORY_UUID =
            ParcelUuid.fromString("74ec2172-0bad-4d01-8f77-997b2be0722a");

    private Preference mPreference;
    @Nullable private Drawable mDefaultIcon;
    // Apps shown on the card, or null when they have to be looked up again.
    @Nullable private List<AirPodsApps.App> mApps;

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
    public void onResume() {
        // Apps may have been installed or removed while the page was in the background.
        mApps = null;
        super.onResume();
    }

    @Override
    protected void init(PreferenceScreen screen) {
        mPreference = screen.findPreference(KEY_AIRPODS_CONTROL_APPS);
        if (mPreference == null) {
            return;
        }
        if (mDefaultIcon == null) {
            mDefaultIcon = mPreference.getIcon();
        }
        mPreference.setOnPreferenceClickListener(this);
        refresh();
    }

    @Override
    protected void refresh() {
        if (mPreference == null) {
            return;
        }
        final boolean available = isAvailable();
        // Battery updates land here often, so only look the apps up when they are not known yet.
        if (available && mApps == null) {
            refreshApps();
        }
        mPreference.setVisible(available);
    }

    private void refreshApps() {
        mApps = AirPodsApps.getLaunchable(mContext);
        if (mApps.size() == 1) {
            final AirPodsApps.App app = mApps.get(0);
            final Drawable icon = AirPodsApps.getIcon(mContext, app);
            mPreference.setTitle(mContext.getString(R.string.open_app_button, app.mName));
            mPreference.setSummary(null);
            mPreference.setIcon(icon != null ? icon : mDefaultIcon);
            return;
        }
        mPreference.setTitle(R.string.airpods_control_apps_title);
        mPreference.setIcon(mDefaultIcon);
        if (mApps.isEmpty()) {
            mPreference.setSummary(R.string.airpods_control_apps_summary);
        } else {
            final List<String> names = new ArrayList<>();
            for (AirPodsApps.App app : mApps) {
                names.add(app.mName);
            }
            mPreference.setSummary(ListFormatter.getInstance().format(names));
        }
    }

    @Override
    public boolean onPreferenceClick(Preference preference) {
        final List<AirPodsApps.App> previous = mApps;
        refreshApps();
        if (previous != null && previous.size() == 1 && mApps.size() <= 1) {
            // A replacement must never inherit a tap intended for the previous app.
            if (previous.equals(mApps) && !AirPodsApps.launch(mContext, mApps.get(0))) {
                refreshApps();
            }
            return true;
        }
        final FragmentManager manager = mFragment.getFragmentManager();
        if (manager != null && !manager.isStateSaved()
                && manager.findFragmentByTag(AirPodsAppsDialogFragment.TAG) == null) {
            new AirPodsAppsDialogFragment().show(manager, AirPodsAppsDialogFragment.TAG);
        }
        return true;
    }
}
