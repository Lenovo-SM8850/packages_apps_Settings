// SPDX-License-Identifier: Apache-2.0

package com.android.settings.bluetooth;

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Looper;
import android.os.Process;
import android.os.UserHandle;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.LooperMode;
import org.robolectric.shadows.ShadowContentResolver;
import org.robolectric.shadows.ShadowLooper;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@LooperMode(LooperMode.Mode.PAUSED)
public class BudsSpatialClientTest {
    private static final String PACKAGE = "com.android.bluetooth.bthelper";
    private static final String AUTHORITY = PACKAGE + ".buds.spatial";
    private static final Uri URI = Uri.parse("content://" + AUTHORITY);
    private static final String ADDRESS = "00:11:22:33:AA:BB";

    private final ArrayDeque<Runnable> mWork = new ArrayDeque<>();
    private final List<Bundle> mResults = new ArrayList<>();
    private final ProviderInfo mInfo = new ProviderInfo();
    private final PackageManager mPackages = mock(PackageManager.class);
    private Context mContext;
    private SpatialProvider mProvider;
    private BudsSpatialClient mClient;

    @Before
    public void setUp() {
        mContext = new ContextWrapper(RuntimeEnvironment.application) {
            @Override
            public PackageManager getPackageManager() {
                return mPackages;
            }
        };
        mInfo.authority = AUTHORITY;
        mInfo.packageName = PACKAGE;
        mInfo.exported = true;
        mInfo.readPermission = PACKAGE + ".permission.MOTION_SETTINGS";
        mInfo.writePermission = mInfo.readPermission;
        mInfo.applicationInfo = new ApplicationInfo();
        mInfo.applicationInfo.uid = Process.myUid();
        when(mPackages.resolveContentProvider(AUTHORITY, 0)).thenReturn(mInfo);
        when(mPackages.checkSignatures("android", PACKAGE))
                .thenReturn(PackageManager.SIGNATURE_MATCH);
        mProvider = new SpatialProvider();
        mProvider.attachInfo(RuntimeEnvironment.application, mInfo);
        ShadowContentResolver.registerProviderInternal(AUTHORITY, mProvider);
        mClient = new BudsSpatialClient(mContext, "00:11:22:33:aa:bb", result -> {
            assertThat(Looper.myLooper()).isEqualTo(Looper.getMainLooper());
            mResults.add(result);
        }, mWork::add);
    }

    @After
    public void tearDown() {
        mClient.stop();
        drain();
    }

    private void drain() {
        ShadowLooper.idleMainLooper();
        while (!mWork.isEmpty()) {
            assertThat(mWork).hasSize(1);
            mWork.remove().run();
            ShadowLooper.idleMainLooper();
        }
    }

    @Test
    public void unsupported_returnsNull() {
        mProvider.result = null;
        mClient.start();
        drain();

        assertThat(mProvider.calls).containsExactly("getState");
        assertThat(mResults).containsExactly((Bundle) null);
    }

    @Test
    public void malformedResponses_returnNull() {
        mProvider.result.putString("spatial", "true");
        mClient.start();
        drain();
        mProvider.result.putBoolean("spatial", false);
        mProvider.result.remove("ready");
        mClient.refresh();
        drain();
        mProvider.result.putBoolean("ready", false);
        mProvider.result.putInt("tracking", 1);
        mClient.refresh();
        drain();

        assertThat(mResults).containsExactly(null, null, null);
    }

    @Test
    public void invalidAddress_neverCallsProvider() {
        mClient = new BudsSpatialClient(mContext, "invalid", mResults::add, mWork::add);
        mClient.start();
        drain();

        assertThat(mResults).containsExactly((Bundle) null);
        assertThat(mProvider.calls).isEmpty();
    }

    @Test
    public void wrongPackageOrSignature_neverDisclosesAddress() {
        mInfo.packageName = "other";
        mClient.start();
        drain();
        mInfo.packageName = PACKAGE;
        when(mPackages.checkSignatures("android", PACKAGE))
                .thenReturn(PackageManager.SIGNATURE_NO_MATCH);
        mClient.setEnabled(false, true);
        drain();

        assertThat(mResults).containsExactly(null, null);
        assertThat(mProvider.calls).isEmpty();
    }

    @Test
    public void missingPermissionOrDifferentUser_neverCallsProvider() {
        mInfo.writePermission = null;
        mClient.start();
        drain();
        mInfo.writePermission = mInfo.readPermission;
        mInfo.applicationInfo.uid = UserHandle.getUid(UserHandle.myUserId() + 1, 10001);
        mClient.setEnabled(false, true);
        drain();

        assertThat(mResults).containsExactly(null, null);
        assertThat(mProvider.calls).isEmpty();
    }

    @Test
    public void stopAndRestart_dropsPostedResultAndPendingWrite() {
        mClient.start();
        assertThat(mProvider.calls).isEmpty();
        mWork.remove().run();
        assertThat(mResults).isEmpty();
        mClient.setEnabled(false, true);
        mClient.stop();
        mClient.start();
        drain();

        assertThat(mProvider.calls).containsExactly("getState", "getState");
        assertThat(mResults).hasSize(1);
        assertThat(mResults.get(0).getBoolean("spatial")).isFalse();
    }

    @Test
    public void stop_beforeQueuedWrite_skipsWriteAndIgnoresNotifications() {
        mClient.start();
        drain();
        mClient.setEnabled(false, true);
        mClient.stop();
        drain();
        mContext.getContentResolver().notifyChange(URI, null);
        mClient.refresh();
        mClient.setEnabled(false, true);
        drain();

        assertThat(mProvider.calls).containsExactly("getState");
        assertThat(mResults).hasSize(1);
    }

    @Test
    public void repeatedRefreshAndNotifications_coalesceAndReportDisabledState() {
        mClient.start();
        mClient.start();
        drain();
        assertThat(mProvider.calls).containsExactly("getState");
        mProvider.result.putBoolean("ready", false);
        mClient.refresh();
        mContext.getContentResolver().notifyChange(URI, null);
        mContext.getContentResolver().notifyChange(URI, null);
        mClient.refresh();
        mClient.refresh();
        drain();

        assertThat(mProvider.calls).containsExactly("getState", "getState", "getState");
        assertThat(mResults).hasSize(2);
        Bundle result = mResults.get(1);
        assertThat(result.getBoolean("ready")).isFalse();
    }

    @Test
    public void setters_sendOnlyEnabledAndReadBackConfirmedState() {
        mClient.start();
        drain();
        mClient.setEnabled(false, true);
        drain();
        mClient.setEnabled(true, true);
        drain();
        mClient.setEnabled(true, false);
        drain();
        assertThat(mProvider.calls).containsExactly("getState", "setSpatial true", "getState",
                "setTracking true", "getState", "setTracking false", "getState").inOrder();
        assertThat(mResults.get(1).getBoolean("spatial")).isTrue();
        assertThat(mResults.get(2).getBoolean("tracking")).isTrue();
        assertThat(mResults.get(3).getBoolean("tracking")).isFalse();
    }

    @Test
    public void identityChangesAfterAcquisition_neverDisclosesAddress() {
        when(mPackages.checkSignatures("android", PACKAGE))
                .thenReturn(PackageManager.SIGNATURE_MATCH, PackageManager.SIGNATURE_NO_MATCH);
        mClient.start();
        drain();
        assertThat(mProvider.calls).isEmpty();
        assertThat(mResults).containsExactly((Bundle) null);
    }

    @Test
    public void failedWrite_returnsNullAndCanRefreshFromNotification() {
        mClient.start();
        drain();
        mProvider.failWrite = true;
        mClient.setEnabled(false, true);
        drain();
        assertThat(mResults.get(1)).isNull();
        mContext.getContentResolver().notifyChange(URI, null);
        drain();

        assertThat(mProvider.calls)
                .containsExactly("getState", "setSpatial true", "getState").inOrder();
        assertThat(mResults.get(2).getBoolean("spatial")).isFalse();
    }

    public static class SpatialProvider extends ContentProvider {
        final List<String> calls = new ArrayList<>();
        Bundle result = new Bundle();
        boolean failWrite;

        @Override
        public boolean onCreate() {
            result.putBoolean("spatial", false);
            result.putBoolean("ready", true);
            result.putBoolean("tracking", false);
            return true;
        }

        @Override
        public Bundle call(String method, String arg, Bundle extras) {
            assertThat(arg).isEqualTo(ADDRESS);
            if ("getState".equals(method)) {
                assertThat(extras).isNull();
                calls.add("getState");
            } else {
                assertThat(method).isAnyOf("setSpatial", "setTracking");
                assertThat(extras.keySet()).containsExactly("enabled");
                boolean value = extras.getBoolean("enabled");
                calls.add(method + " " + value);
                if (failWrite) {
                    throw new IllegalStateException();
                }
                result.putBoolean("setSpatial".equals(method) ? "spatial" : "tracking", value);
                return null;
            }
            return result == null ? null : new Bundle(result);
        }

        @Override
        public Cursor query(Uri uri, String[] projection, String selection,
                String[] selectionArgs, String sortOrder) {
            throw new UnsupportedOperationException();
        }

        @Override
        public String getType(Uri uri) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Uri insert(Uri uri, ContentValues values) {
            throw new UnsupportedOperationException();
        }

        @Override
        public int delete(Uri uri, String selection, String[] selectionArgs) {
            throw new UnsupportedOperationException();
        }

        @Override
        public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
            throw new UnsupportedOperationException();
        }
    }
}
