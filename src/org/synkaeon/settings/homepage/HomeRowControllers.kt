/*
 * SPDX-FileCopyrightText: Synkaeon
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.homepage

import android.bluetooth.BluetoothManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.R
import com.android.settings.activityembedding.ActivityEmbeddingRulesController
import com.android.settings.bluetooth.TopLevelBluetoothDashboardController
import com.android.settings.core.BasePreferenceController
import com.android.settings.wifi.WifiSummaryRepository
import com.android.settingslib.look.SettingsLook
import com.android.settingslib.look.SettingsLookChoice
import com.android.settingslib.spa.framework.util.collectLatestWithLifecycle
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/**
 * A row that is only there while the user wants more rows on the first page of Settings. Without a
 * choice of the user, a look has the rows that its system has.
 */
abstract class HomeRowController(context: Context, preferenceKey: String) :
    BasePreferenceController(context, preferenceKey), DefaultLifecycleObserver {

    protected var preference: Preference? = null
        private set

    /** Whether the phone has what the row is about. Only asked while the rows are on. */
    protected abstract fun hasFeature(): Boolean

    final override fun getAvailabilityStatus(): Int =
        if (areRowsOn() && hasFeature()) AVAILABLE_UNSEARCHABLE else CONDITIONALLY_UNAVAILABLE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        preference = screen.findPreference(preferenceKey)
    }

    override fun onResume(owner: LifecycleOwner) {
        // The switch is on a page that was opened from this one.
        preference?.isVisible = isAvailable
    }

    private fun areRowsOn(): Boolean {
        val readSetting = { key: String, default: Int ->
            Settings.Secure.getInt(mContext.contentResolver, key, default)
        }
        return when (readSetting(SETTING, NOT_SET)) {
            NOT_SET -> SettingsLookChoice.read(readSetting).look != SettingsLook.STOCK
            0 -> false
            else -> true
        }
    }

    companion object {
        /** A secure setting of each user. */
        const val SETTING = "settings_home_rows"
        private const val NOT_SET = -1
    }
}

/** Wi-Fi with the network it is connected to. */
class HomeWifiController(context: Context, preferenceKey: String) :
    HomeRowController(context, preferenceKey) {

    override fun hasFeature(): Boolean =
        mContext.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI)

    override fun onViewCreated(viewLifecycleOwner: LifecycleOwner) {
        // Starts anew with the page, and listens to nothing while the row is hidden.
        flow { if (isAvailable) emitAll(WifiSummaryRepository(mContext).summaryFlow()) }
            .collectLatestWithLifecycle(viewLifecycleOwner) {
                // The name of the network is not known without the permission for the location.
                preference?.summary =
                    it.ifBlank { mContext.getString(R.string.wifi_display_status_connected) }
            }
    }
}

/** Bluetooth with the connected devices, as on the first page for large screens. */
class HomeBluetoothController(context: Context, preferenceKey: String) :
    HomeRowController(context, preferenceKey) {

    private val state by lazy { TopLevelBluetoothDashboardController(mContext, preferenceKey) }
    private var screen: PreferenceScreen? = null
    private var isListening = false

    override fun hasFeature(): Boolean =
        mContext.getSystemService(BluetoothManager::class.java)?.adapter != null

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        this.screen = screen
    }

    override fun onStart(owner: LifecycleOwner) {
        val screen = screen ?: return
        if (!isAvailable) return
        // It hides the row on a phone. onResume shows it again.
        state.displayPreference(screen)
        state.onStart(owner)
        isListening = true
    }

    override fun onStop(owner: LifecycleOwner) {
        if (isListening) state.onStop(owner)
        isListening = false
    }
}

/** The settings of the launcher that is the default now. */
class HomeScreenController(context: Context, preferenceKey: String) :
    HomeRowController(context, preferenceKey) {

    override fun hasFeature(): Boolean = findLauncherSettings() != null

    override fun handlePreferenceTreeClick(preference: Preference): Boolean {
        if (preference.key != preferenceKey) return super.handlePreferenceTreeClick(preference)
        val settings = findLauncherSettings() ?: return true
        ActivityEmbeddingRulesController.registerTwoPanePairRuleForSettingsHome(
            mContext, settings, null /* secondaryIntentAction */, true /* clearTop */)
        preference.context.startActivity(
            Intent(Intent.ACTION_APPLICATION_PREFERENCES).setComponent(settings))
        return true
    }

    private fun findLauncherSettings(): ComponentName? {
        val packageManager = mContext.packageManager
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val launcher =
            packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo
                ?: return null
        val settings =
            Intent(Intent.ACTION_APPLICATION_PREFERENCES).setPackage(launcher.packageName)
        return packageManager.resolveActivity(settings, 0)?.activityInfo
            ?.takeIf { it.exported }
            ?.let { ComponentName(it.packageName, it.name) }
    }
}

/** The page of the lock screen, and on that page the one of Aeon Lab. */
class LockScreenRowController(context: Context, preferenceKey: String) :
    HomeRowController(context, preferenceKey) {

    override fun hasFeature(): Boolean = true
}
