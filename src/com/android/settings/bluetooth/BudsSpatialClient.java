// SPDX-License-Identifier: Apache-2.0

package com.android.settings.bluetooth;

import android.bluetooth.BluetoothAdapter;
import android.content.ContentProviderClient;
import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.UserHandle;

import androidx.annotation.VisibleForTesting;

import com.android.settingslib.utils.ThreadUtils;

import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

final class BudsSpatialClient {
    private static final String PACKAGE = "com.android.bluetooth.bthelper";
    private static final String PERMISSION = PACKAGE + ".permission.MOTION_SETTINGS";
    private static final Uri URI = Uri.parse("content://" + PACKAGE + ".buds.spatial");

    private final Handler mMain = new Handler(Looper.getMainLooper());
    private final Context mContext;
    private final String mAddress;
    private final Consumer<Bundle> mOnResult;
    private final Executor mBackground;

    // Each start has a distinct observer, also used to invalidate work across stops.
    private volatile ContentObserver mObserver;
    private boolean mRunning;
    private boolean mRefreshPending;
    private String mPendingMethod;
    private boolean mPendingValue;

    // Only accessed by the single background operation in flight.
    private ContentObserver mRegisteredObserver;

    BudsSpatialClient(Context context, String address, Consumer<Bundle> onResult) {
        this(context, address, onResult, ThreadUtils::postOnBackgroundThread);
    }

    @VisibleForTesting
    BudsSpatialClient(Context context, String address, Consumer<Bundle> onResult,
            Executor background) {
        mContext = context;
        mAddress = address == null ? null : address.toUpperCase(Locale.ROOT);
        mOnResult = onResult;
        mBackground = background;
    }

    void start() {
        if (mObserver != null) {
            return;
        }
        mObserver = new ContentObserver(mMain) {
            @Override
            public void onChange(boolean selfChange) {
                if (mObserver == this) {
                    refresh();
                }
            }
        };
        refresh();
    }

    void stop() {
        if (mObserver == null) {
            return;
        }
        mObserver = null;
        mPendingMethod = null;
        mRefreshPending = false;
        schedule();
    }

    void refresh() {
        if (mObserver != null) {
            mRefreshPending = true;
            schedule();
        }
    }

    void setEnabled(boolean tracking, boolean value) {
        if (mObserver != null) {
            mPendingMethod = tracking ? "setTracking" : "setSpatial";
            mPendingValue = value;
            schedule();
        }
    }

    private void schedule() {
        if (mRunning) {
            return;
        }
        mRunning = true;
        ContentObserver observer = mObserver;
        String method = mPendingMethod;
        boolean value = mPendingValue;
        mPendingMethod = null;
        mRefreshPending = false;
        mBackground.execute(() -> {
            Bundle result = null;
            try {
                result = request(observer, method, value);
            } catch (RuntimeException e) {
                // Provider removal, permission changes and malformed parcels mean unavailable.
            } finally {
                Bundle state = result;
                mMain.post(() -> {
                    mRunning = false;
                    if (mObserver != observer || mPendingMethod != null || mRefreshPending) {
                        schedule();
                    } else if (observer != null) {
                        mOnResult.accept(state);
                    }
                });
            }
        });
    }

    private Bundle request(ContentObserver observer, String method, boolean value) {
        ContentResolver resolver = mContext.getContentResolver();
        if (mRegisteredObserver != null && mRegisteredObserver != observer) {
            ContentObserver previous = mRegisteredObserver;
            mRegisteredObserver = null;
            resolver.unregisterContentObserver(previous);
        }
        if (observer == null || observer != mObserver
                || !BluetoothAdapter.checkBluetoothAddress(mAddress) || !isTrusted()) {
            return null;
        }
        if (mRegisteredObserver == null) {
            resolver.registerContentObserver(URI, false, observer);
            mRegisteredObserver = observer;
        }
        // Pin the provider and recheck its identity before disclosing the address.
        try (ContentProviderClient provider = resolver.acquireContentProviderClient(URI)) {
            if (provider == null || !isTrusted() || observer != mObserver) {
                return null;
            }
            ContentResolver client = ContentResolver.wrap(provider);
            if (method != null) {
                Bundle extras = new Bundle();
                extras.putBoolean("enabled", value);
                client.call(URI, method, mAddress, extras);
                if (observer != mObserver || !isTrusted()) {
                    return null;
                }
            }
            // Setters return no state. Only getState confirms the actual switches.
            Bundle result = client.call(URI, "getState", mAddress, null);
            return isValid(result) ? result : null;
        }
    }

    private boolean isTrusted() {
        PackageManager pm = mContext.getPackageManager();
        ProviderInfo info = pm.resolveContentProvider(URI.getAuthority(), 0);
        return info != null && info.exported && PACKAGE.equals(info.packageName)
                && info.applicationInfo != null
                && mContext.getUserId() == UserHandle.myUserId()
                && UserHandle.getUserId(info.applicationInfo.uid) == UserHandle.myUserId()
                && PERMISSION.equals(info.readPermission)
                && PERMISSION.equals(info.writePermission)
                && pm.checkSignatures("android", PACKAGE) == PackageManager.SIGNATURE_MATCH;
    }

    @SuppressWarnings("deprecation")
    private static boolean isValid(Bundle result) {
        return result != null && result.size() == 3
                && result.get("ready") instanceof Boolean
                && result.get("spatial") instanceof Boolean
                && result.get("tracking") instanceof Boolean;
    }
}
