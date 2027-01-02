/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.bluetooth;

import android.app.Dialog;
import android.app.settings.SettingsEnums;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.android.settings.R;
import com.android.settings.core.instrumentation.InstrumentedDialogFragment;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Lists the installed open-source apps that control AirPods. When there are none, recommends all
 * known ones, in a different random order on every opening.
 */
public class AirPodsAppsDialogFragment extends InstrumentedDialogFragment {
    public static final String TAG = "AirPodsAppsDialog";

    private static final String KEY_ORDER = "order";

    private int[] mOrder;
    private ViewGroup mContainer;
    // Installed apps the rows were built for, or null before the first build.
    @Nullable private List<AirPodsApps.App> mInstalled;

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.PAGE_UNKNOWN;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putIntArray(KEY_ORDER, mOrder);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        final int count = AirPodsApps.ALL.size();
        mOrder = savedInstanceState != null ? savedInstanceState.getIntArray(KEY_ORDER) : null;
        if (mOrder == null || mOrder.length != count) {
            final List<Integer> indices = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                indices.add(i);
            }
            Collections.shuffle(indices);
            mOrder = new int[count];
            for (int i = 0; i < count; i++) {
                mOrder[i] = indices.get(i);
            }
        }

        final View view = LayoutInflater.from(requireContext())
                .inflate(R.layout.airpods_apps_dialog, null);
        mContainer = view.requireViewById(R.id.apps_container);
        mInstalled = null;
        refreshApps();

        return new AlertDialog.Builder(requireContext())
                .setTitle(R.string.airpods_control_apps_title)
                .setView(view)
                .setPositiveButton(R.string.bluetooth_key_missing_close, null)
                .create();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshApps();
    }

    /** Rebuilds the rows if the set of installed apps has changed. */
    private void refreshApps() {
        final List<AirPodsApps.App> installed = AirPodsApps.getLaunchable(requireContext());
        if (installed.equals(mInstalled)) {
            return;
        }
        mInstalled = installed;
        mContainer.removeAllViews();
        // The message above the rows only makes sense for recommendations.
        ((ViewGroup) mContainer.getParent()).getChildAt(0)
                .setVisibility(installed.isEmpty() ? View.VISIBLE : View.GONE);
        if (installed.isEmpty()) {
            for (int index : mOrder) {
                final AirPodsApps.App app = AirPodsApps.ALL.get(index);
                final View item = addItem(app);
                bindLink(item.requireViewById(R.id.google_play), app.mName, app.mPlayUrl,
                        R.string.airpods_control_apps_google_play);
                bindLink(item.requireViewById(R.id.github), app.mName, app.mGithubUrl,
                        R.string.airpods_control_apps_github);
            }
        } else {
            for (AirPodsApps.App app : installed) {
                bindOpen(addItem(app), app);
            }
        }
    }

    private View addItem(AirPodsApps.App app) {
        final View item = LayoutInflater.from(mContainer.getContext())
                .inflate(R.layout.airpods_apps_dialog_item, mContainer, false);
        ((TextView) item.requireViewById(R.id.app_name)).setText(app.mName);
        mContainer.addView(item);
        return item;
    }

    private void bindOpen(View item, AirPodsApps.App app) {
        item.requireViewById(R.id.github).setVisibility(View.GONE);
        final MaterialButton button = item.requireViewById(R.id.google_play);
        button.setIcon(null);
        button.setText(R.string.credman_button_open);
        button.setContentDescription(getString(R.string.open_app_button, app.mName));
        button.setOnClickListener(v -> {
            if (!AirPodsApps.launch(requireContext(), app)) {
                refreshApps();
            }
        });
    }

    private void bindLink(View button, String name, @Nullable String url, int labelResId) {
        if (url == null) {
            button.setVisibility(View.GONE);
            return;
        }
        button.setContentDescription(
                getString(R.string.airpods_control_apps_open, name, getString(labelResId)));
        button.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (ActivityNotFoundException e) {
                Log.w(TAG, "No activity can open " + url, e);
            }
        });
    }
}
