/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.look

import android.content.Context
import android.os.storage.StorageManager
import android.util.Log
import android.view.View
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.android.settings.R
import com.android.settingslib.deviceinfo.PrivateStorageInfo
import com.android.settingslib.deviceinfo.StorageManagerVolumeProvider
import com.android.settingslib.look.SettingsLook
import com.android.settingslib.utils.ThreadUtils
import java.io.IOException

/**
 * The storage on the page about the phone. In ColorOS it has a bar below its text, which shows how
 * much of it is used.
 */
class StorageRowPreference(context: Context) : Preference(context) {

    private var percent = NOT_READ

    init {
        if (SettingsLook.of(context) == SettingsLook.COLOR_OS) {
            layoutResource = R.layout.look_storage_row
        }
    }

    override fun onAttached() {
        super.onAttached()
        if (SettingsLook.of(context) != SettingsLook.COLOR_OS) return
        val manager = context.getSystemService(StorageManager::class.java) ?: return
        ThreadUtils.postOnBackgroundThread {
            val read = readPercent(StorageManagerVolumeProvider(manager))
            ThreadUtils.postOnMainThread {
                percent = read
                notifyChanged()
            }
        }
    }

    private fun readPercent(volumes: StorageManagerVolumeProvider): Int =
        try {
            percentOf(PrivateStorageInfo.getPrivateStorageInfo(volumes))
        } catch (e: IOException) {
            Log.w(TAG, "No bar without the size of the storage", e)
            NOT_READ
        }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val bar = holder.findViewById(R.id.look_storage_bar) as? BatteryBarView ?: return
        bar.visibility = if (percent == NOT_READ) View.GONE else View.VISIBLE
        bar.percent = percent.coerceAtLeast(0)
    }

    companion object {
        private const val TAG = "StorageRowPreference"
        private const val NOT_READ = -1

        /** How much of the storage is used, or a negative number if its size is not known. */
        fun percentOf(info: PrivateStorageInfo): Int =
            if (info.totalBytes <= 0) NOT_READ
            else (100 * (info.totalBytes - info.freeBytes) / info.totalBytes).toInt()
    }
}
