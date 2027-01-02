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
public class AirPodsMotionClientTest {
    private static final String PACKAGE = "com.android.bluetooth.bthelper";
    private static final String AUTHORITY = PACKAGE + ".motion";
    private static final Uri URI = Uri.parse("content://" + AUTHORITY);
    private static final String ADDRESS = "00:11:22:33:AA:BB";

    private final ArrayDeque<Runnable> mWork = new ArrayDeque<>();
    private final List<Bundle> mResults = new ArrayList<>();
    private final ProviderInfo mInfo = new ProviderInfo();
    private final PackageManager mPackages = mock(PackageManager.class);
    private Context mContext;
    private MotionProvider mProvider;
    private AirPodsMotionClient mClient;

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
        mProvider = new MotionProvider();
        mProvider.attachInfo(RuntimeEnvironment.application, mInfo);
        ShadowContentResolver.registerProviderInternal(AUTHORITY, mProvider);
        mClient = new AirPodsMotionClient(mContext, "00:11:22:33:aa:bb", result -> {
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

        assertThat(mProvider.calls).containsExactly("get");
        assertThat(mResults).containsExactly((Bundle) null);
    }

    @Test
    public void malformedResponses_returnNull() {
        mProvider.result.putString("alternate", "true");
        mClient.start();
        drain();
        mProvider.result.putBoolean("alternate", false);
        mProvider.result.remove("enabled");
        mClient.refresh();
        drain();
        mProvider.result.putBoolean("enabled", false);
        mProvider.result.putString("summary", " ");
        mClient.refresh();
        drain();

        assertThat(mResults).containsExactly(null, null, null);
    }

    @Test
    public void invalidAddress_neverCallsProvider() {
        mClient = new AirPodsMotionClient(mContext, "invalid", mResults::add, mWork::add);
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
        mClient.setAlternate(true);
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
        mClient.setAlternate(true);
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
        mClient.setAlternate(true);
        mClient.stop();
        mClient.start();
        drain();

        assertThat(mProvider.calls).containsExactly("get", "get");
        assertThat(mResults).hasSize(1);
        assertThat(mResults.get(0).getBoolean("alternate")).isFalse();
    }

    @Test
    public void stop_beforeQueuedWrite_skipsWriteAndIgnoresNotifications() {
        mClient.start();
        drain();
        mClient.setAlternate(true);
        mClient.stop();
        drain();
        mContext.getContentResolver().notifyChange(URI, null);
        mClient.refresh();
        mClient.setAlternate(true);
        drain();

        assertThat(mProvider.calls).containsExactly("get");
        assertThat(mResults).hasSize(1);
    }

    @Test
    public void repeatedRefreshAndNotifications_coalesceAndReportDisabledState() {
        mClient.start();
        mClient.start();
        drain();
        assertThat(mProvider.calls).containsExactly("get");
        mProvider.result.putBoolean("enabled", false);
        mClient.refresh();
        mContext.getContentResolver().notifyChange(URI, null);
        mContext.getContentResolver().notifyChange(URI, null);
        mClient.refresh();
        mClient.refresh();
        drain();

        assertThat(mProvider.calls).containsExactly("get", "get", "get");
        assertThat(mResults).hasSize(2);
        Bundle result = mResults.get(1);
        assertThat(result.getBoolean("enabled")).isFalse();
        assertThat(result.getString("title")).isEqualTo("title");
        assertThat(result.getString("summary")).isEqualTo("summary");
    }

    @Test
    public void repeatedSet_keepsOnlyLastPendingValueAndSuppressesStaleResults() {
        mClient.start();
        mClient.setAlternate(false);
        mClient.setAlternate(true);
        mClient.refresh();
        drain();

        assertThat(mProvider.calls).containsExactly("get", "set true").inOrder();
        assertThat(mResults).hasSize(1);
        assertThat(mResults.get(0).getBoolean("alternate")).isTrue();
    }

    @Test
    public void failedWrite_returnsNullAndCanRefreshFromNotification() {
        mClient.start();
        drain();
        mProvider.failWrite = true;
        mClient.setAlternate(true);
        drain();
        assertThat(mResults.get(1)).isNull();
        mContext.getContentResolver().notifyChange(URI, null);
        drain();

        assertThat(mProvider.calls).containsExactly("get", "set true", "get").inOrder();
        assertThat(mResults.get(2).getBoolean("alternate")).isFalse();
    }

    public static class MotionProvider extends ContentProvider {
        final List<String> calls = new ArrayList<>();
        Bundle result = new Bundle();
        boolean failWrite;

        @Override
        public boolean onCreate() {
            result.putBoolean("alternate", false);
            result.putBoolean("enabled", true);
            result.putString("title", "title");
            result.putString("summary", "summary");
            return true;
        }

        @Override
        public Bundle call(String method, String arg, Bundle extras) {
            assertThat(arg).isEqualTo(ADDRESS);
            if ("get".equals(method)) {
                assertThat(extras).isNull();
                calls.add("get");
            } else {
                assertThat(method).isEqualTo("set");
                assertThat(extras.keySet()).containsExactly("alternate");
                boolean value = extras.getBoolean("alternate");
                calls.add("set " + value);
                if (failWrite) {
                    throw new SecurityException();
                }
                result.putBoolean("alternate", value);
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
