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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Lists open-source apps that control AirPods, in a different random order on every opening. */
public class AirPodsAppsDialogFragment extends InstrumentedDialogFragment {
    public static final String TAG = "AirPodsAppsDialog";

    private static final String KEY_ORDER = "order";

    // Name, Google Play URL (null when not published there) and GitHub URL of each app.
    private static final String[][] APPS = {
        {"LibrePods",
                "https://play.google.com/store/apps/details?id=me.kavishdevar.librepods",
                "https://github.com/librepods-org/librepods"},
        {"CAPod",
                "https://play.google.com/store/apps/details?id=eu.darken.capod",
                "https://github.com/d4rken-org/capod"},
        {"PairFree",
                null,
                "https://github.com/Omega-Destroyer/PairFree"},
    };

    private int[] mOrder;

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
        mOrder = savedInstanceState != null ? savedInstanceState.getIntArray(KEY_ORDER) : null;
        if (mOrder == null || mOrder.length != APPS.length) {
            final List<Integer> indices = new ArrayList<>();
            for (int i = 0; i < APPS.length; i++) {
                indices.add(i);
            }
            Collections.shuffle(indices);
            mOrder = new int[APPS.length];
            for (int i = 0; i < APPS.length; i++) {
                mOrder[i] = indices.get(i);
            }
        }

        final LayoutInflater inflater = LayoutInflater.from(requireContext());
        final View view = inflater.inflate(R.layout.airpods_apps_dialog, null);
        final ViewGroup container = view.requireViewById(R.id.apps_container);
        for (int index : mOrder) {
            final String[] app = APPS[index];
            final View item = inflater.inflate(R.layout.airpods_apps_dialog_item, container, false);
            ((TextView) item.requireViewById(R.id.app_name)).setText(app[0]);
            bindLink(item.requireViewById(R.id.google_play), app[0], app[1],
                    R.string.airpods_control_apps_google_play);
            bindLink(item.requireViewById(R.id.github), app[0], app[2],
                    R.string.airpods_control_apps_github);
            container.addView(item);
        }

        return new AlertDialog.Builder(requireContext())
                .setTitle(R.string.airpods_control_apps_title)
                .setView(view)
                .setPositiveButton(R.string.bluetooth_key_missing_close, null)
                .create();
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
