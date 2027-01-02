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

final class AirPodsMotionClient {
    private static final String PACKAGE = "com.android.bluetooth.bthelper";
    private static final String PERMISSION = PACKAGE + ".permission.MOTION_SETTINGS";
    private static final Uri URI = Uri.parse("content://" + PACKAGE + ".motion");

    private final Handler mMain = new Handler(Looper.getMainLooper());
    private final Context mContext;
    private final String mAddress;
    private final Consumer<Bundle> mOnResult;
    private final Executor mBackground;

    // Each start has a distinct observer, also used to invalidate work across stops.
    private volatile ContentObserver mObserver;
    private boolean mRunning;
    private boolean mRefreshPending;
    private Boolean mPendingSet;

    // Only accessed by the single background operation in flight.
    private ContentObserver mRegisteredObserver;

    AirPodsMotionClient(Context context, String address, Consumer<Bundle> onResult) {
        this(context, address, onResult, ThreadUtils::postOnBackgroundThread);
    }

    @VisibleForTesting
    AirPodsMotionClient(Context context, String address, Consumer<Bundle> onResult,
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
        mPendingSet = null;
        mRefreshPending = false;
        schedule();
    }

    void refresh() {
        if (mObserver != null) {
            mRefreshPending = true;
            schedule();
        }
    }

    void setAlternate(boolean value) {
        if (mObserver != null) {
            mPendingSet = value;
            schedule();
        }
    }

    private void schedule() {
        if (mRunning) {
            return;
        }
        mRunning = true;
        ContentObserver observer = mObserver;
        Boolean value = mPendingSet;
        mPendingSet = null;
        mRefreshPending = false;
        mBackground.execute(() -> {
            Bundle result = request(observer, value);
            mMain.post(() -> {
                mRunning = false;
                if (mObserver != observer || mPendingSet != null || mRefreshPending) {
                    schedule();
                } else if (observer != null) {
                    mOnResult.accept(result);
                }
            });
        });
    }

    private Bundle request(ContentObserver observer, Boolean value) {
        try {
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
                Bundle extras = null;
                if (value != null) {
                    extras = new Bundle();
                    extras.putBoolean("alternate", value);
                }
                Bundle result = ContentResolver.wrap(provider).call(
                        URI, value == null ? "get" : "set", mAddress, extras);
                return isValid(result) ? result : null;
            }
        } catch (RuntimeException e) {
            // Provider removal, permission changes and malformed parcels mean unavailable.
            return null;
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
        return result != null && result.size() == 4
                && result.get("alternate") instanceof Boolean
                && result.get("enabled") instanceof Boolean
                && result.get("title") instanceof String
                && !result.getString("title").isBlank()
                && result.get("summary") instanceof String
                && !result.getString("summary").isBlank();
    }
}
