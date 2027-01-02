/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.bluetooth;

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.robolectric.Shadows.shadowOf;

import android.bluetooth.BluetoothDevice;
import android.content.ComponentName;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.icu.text.ListFormatter;
import android.os.Bundle;
import android.os.ParcelUuid;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.fragment.app.FragmentActivity;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settingslib.bluetooth.CachedBluetoothDevice;
import com.android.settingslib.core.lifecycle.Lifecycle;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.ShadowLooper;
import org.robolectric.shadows.ShadowPackageManager;

import java.util.ArrayList;
import java.util.List;

/** Tests the AirPods apps card together with its dialog. */
@RunWith(RobolectricTestRunner.class)
public class AirPodsAppsTest {
    private static final String CAPOD = "eu.darken.capod";
    private static final String LIBREPODS = "me.kavishdevar.librepods";
    private static final String PAIRFREE = "io.github.omegadestroyer.pairfree";
    private static final ParcelUuid AIRPODS_UUID =
            ParcelUuid.fromString("74ec2172-0bad-4d01-8f77-997b2be0722a");

    private final Drawable mDefaultIcon = new ColorDrawable(Color.RED);
    private final BluetoothDevice mDevice = mock(BluetoothDevice.class);

    private ActivityController<TestActivity> mActivityController;
    private TestActivity mActivity;
    private ShadowPackageManager mPackageManager;
    private Lifecycle mLifecycle;
    private Preference mPreference;
    private BluetoothDetailsAirPodsAppsController mController;

    @Before
    public void setUp() {
        mActivityController = Robolectric.buildActivity(TestActivity.class);
        mActivityController.setup();
        mActivity = mActivityController.get();
        mPackageManager = shadowOf(mActivity.getPackageManager());

        final TestFragment fragment = new TestFragment();
        mActivity.getSupportFragmentManager().beginTransaction().add(fragment, "host").commitNow();

        when(mDevice.getUuids()).thenReturn(new ParcelUuid[] {AIRPODS_UUID});
        final CachedBluetoothDevice cachedDevice = mock(CachedBluetoothDevice.class);
        when(cachedDevice.getDevice()).thenReturn(mDevice);

        mLifecycle = new Lifecycle(() -> mLifecycle);
        mController = new BluetoothDetailsAirPodsAppsController(
                mActivity, fragment, cachedDevice, mLifecycle);
        mPreference = new Preference(mActivity);
        mPreference.setKey(mController.getPreferenceKey());
        mPreference.setIcon(mDefaultIcon);
    }

    @After
    public void tearDown() {
        mActivityController.close();
    }

    @Test
    public void notAirPods_cardHidden() {
        when(mDevice.getUuids()).thenReturn(new ParcelUuid[0]);
        install(CAPOD);

        showCard();

        assertThat(mPreference.isVisible()).isFalse();
    }

    @Test
    public void noApps_recommendsAllAndKeepsOrderOnRotation() {
        showCard();
        assertRecommendationCard();

        click();

        final List<String> names = rowNames();
        assertThat(names).containsExactly("CAPod", "LibrePods", "PairFree");
        assertThat(message().getVisibility()).isEqualTo(View.VISIBLE);
        assertThat(row("CAPod").findViewById(R.id.github).getVisibility())
                .isEqualTo(View.VISIBLE);

        mActivityController.recreate();
        mActivity = mActivityController.get();
        ShadowLooper.idleMainLooper();

        assertThat(rowNames()).containsExactlyElementsIn(names).inOrder();
        assertNothingStarted();
    }

    @Test
    public void oneApp_cardOpensItDirectly() {
        final Drawable icon = new ColorDrawable(Color.BLUE);
        install(LIBREPODS);
        mPackageManager.setApplicationIcon(LIBREPODS, icon);

        showCard();

        assertThat(mPreference.isVisible()).isTrue();
        assertThat(mPreference.getTitle().toString()).isEqualTo(openLabel("LibrePods"));
        assertThat(mPreference.getSummary()).isNull();
        assertThat(mPreference.getIcon()).isSameInstanceAs(icon);
        assertNothingStarted();

        click();

        assertStarted(LIBREPODS);
        assertThat(dialog()).isNull();
    }

    @Test
    public void secondAppAddedBeforeTap_opensChooser() {
        install(LIBREPODS);
        showCard();
        install(CAPOD);

        click();

        assertNothingStarted();
        assertThat(rowNames()).containsExactly("CAPod", "LibrePods").inOrder();
    }

    @Test
    public void oneApp_replacedBeforeTap_onlyUpdatesCard() {
        install(LIBREPODS);
        showCard();
        mPackageManager.removeActivity(new ComponentName(LIBREPODS, LIBREPODS + ".Main"));
        install(CAPOD);

        click();

        assertNothingStarted();
        assertThat(dialog()).isNull();
        assertThat(mPreference.getTitle().toString()).isEqualTo(openLabel("CAPod"));
    }

    @Test
    public void oneApp_removedBeforeTap_restoresRecommendation() {
        install(LIBREPODS);
        showCard();
        mPackageManager.removeActivity(new ComponentName(LIBREPODS, LIBREPODS + ".Main"));

        click();

        assertNothingStarted();
        assertThat(dialog()).isNull();
        assertRecommendationCard();
    }

    @Test
    public void twoApps_dialogListsOnlyInstalled() {
        install(PAIRFREE);
        install(CAPOD);

        showCard();
        assertInstalledCard("CAPod", "PairFree");
        click();

        assertThat(rowNames()).containsExactly("CAPod", "PairFree").inOrder();
    }

    @Test
    public void threeApps_dialogIsSortedAndOpensChosenApp() {
        install(PAIRFREE);
        install(LIBREPODS);
        install(CAPOD);

        showCard();
        assertInstalledCard("CAPod", "LibrePods", "PairFree");
        click();

        assertThat(rowNames()).containsExactly("CAPod", "LibrePods", "PairFree").inOrder();
        assertThat(message().getVisibility()).isEqualTo(View.GONE);
        for (String name : rowNames()) {
            final TextView open = row(name).findViewById(R.id.google_play);
            assertThat(open.getText().toString())
                    .isEqualTo(mActivity.getString(R.string.credman_button_open));
            assertThat(open.getContentDescription().toString()).isEqualTo(openLabel(name));
            assertThat(row(name).findViewById(R.id.github).getVisibility()).isEqualTo(View.GONE);
        }
        assertNothingStarted();

        row("PairFree").findViewById(R.id.google_play).performClick();

        assertStarted(PAIRFREE);
    }

    @Test
    public void dialog_removedApp_dropsRowWithoutOpeningAnything() {
        install(CAPOD);
        install(LIBREPODS);
        showCard();
        click();
        mPackageManager.removeActivity(new ComponentName(CAPOD, CAPOD + ".Main"));

        row("CAPod").findViewById(R.id.google_play).performClick();

        assertNothingStarted();
        assertThat(rowNames()).containsExactly("LibrePods");
    }

    @Test
    public void dialog_appInstalledWhilePaused_listsItOnResume() {
        showCard();
        click();

        mActivityController.pause();
        install(CAPOD);
        mActivityController.resume();
        ShadowLooper.idleMainLooper();

        assertThat(rowNames()).containsExactly("CAPod");
        assertThat(message().getVisibility()).isEqualTo(View.GONE);
        assertNothingStarted();
    }

    @Test
    public void installedApps_areLookedUpOnResumeButNotOnDeviceUpdates() {
        showCard();
        install(CAPOD);

        mController.onDeviceAttributesChanged();
        assertRecommendationCard();

        mController.onPause();
        mController.onResume();
        assertThat(mPreference.getTitle().toString()).isEqualTo(openLabel("CAPod"));
        assertNothingStarted();
    }

    private void install(String packageName) {
        final ComponentName component = new ComponentName(packageName, packageName + ".Main");
        final IntentFilter filter = new IntentFilter(Intent.ACTION_MAIN);
        filter.addCategory(Intent.CATEGORY_LAUNCHER);
        mPackageManager.addActivityIfNotPresent(component);
        mPackageManager.addIntentFilterForActivity(component, filter);
    }

    private void showCard() {
        final PreferenceScreen screen =
                new PreferenceManager(mActivity).createPreferenceScreen(mActivity);
        screen.addPreference(mPreference);
        mController.displayPreference(screen);
        mController.onResume();
    }

    private void click() {
        mController.onPreferenceClick(mPreference);
        ShadowLooper.idleMainLooper();
    }

    private String openLabel(String name) {
        return mActivity.getString(R.string.open_app_button, name);
    }

    private AirPodsAppsDialogFragment dialog() {
        return (AirPodsAppsDialogFragment) mActivity.getSupportFragmentManager()
                .findFragmentByTag(AirPodsAppsDialogFragment.TAG);
    }

    private ViewGroup rows() {
        return dialog().requireDialog().findViewById(R.id.apps_container);
    }

    private View message() {
        return ((ViewGroup) rows().getParent()).getChildAt(0);
    }

    private List<String> rowNames() {
        final List<String> names = new ArrayList<>();
        for (int i = 0; i < rows().getChildCount(); i++) {
            final TextView name = rows().getChildAt(i).findViewById(R.id.app_name);
            names.add(name.getText().toString());
        }
        return names;
    }

    private View row(String name) {
        return rows().getChildAt(rowNames().indexOf(name));
    }

    private void assertRecommendationCard() {
        assertThat(mPreference.isVisible()).isTrue();
        assertThat(mPreference.getTitle().toString())
                .isEqualTo(mActivity.getString(R.string.airpods_control_apps_title));
        assertThat(mPreference.getSummary().toString())
                .isEqualTo(mActivity.getString(R.string.airpods_control_apps_summary));
        assertThat(mPreference.getIcon()).isSameInstanceAs(mDefaultIcon);
    }

    private void assertInstalledCard(Object... names) {
        assertThat(mPreference.getTitle().toString())
                .isEqualTo(mActivity.getString(R.string.airpods_control_apps_title));
        assertThat(mPreference.getSummary().toString())
                .isEqualTo(ListFormatter.getInstance().format(names));
        assertThat(mPreference.getIcon()).isSameInstanceAs(mDefaultIcon);
    }

    private void assertStarted(String packageName) {
        final Intent intent = shadowOf(mActivity).getNextStartedActivity();
        assertThat(intent).isNotNull();
        assertThat(intent.getComponent().getPackageName()).isEqualTo(packageName);
        assertNothingStarted();
    }

    private void assertNothingStarted() {
        assertThat(shadowOf(mActivity).getNextStartedActivity()).isNull();
    }

    /** Host with the theme of the real page, which the dialog's buttons need. */
    public static class TestActivity extends FragmentActivity {
        @Override
        protected void onCreate(Bundle savedInstanceState) {
            setTheme(R.style.Theme_SubSettings_Expressive);
            super.onCreate(savedInstanceState);
        }
    }

    /** Minimal page that only provides a fragment manager. */
    public static class TestFragment extends PreferenceFragmentCompat {
        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            setPreferenceScreen(getPreferenceManager().createPreferenceScreen(requireContext()));
        }
    }
}
