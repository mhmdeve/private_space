package com.loopguy.privatespace.blackboxprototype;

import android.app.Application;
import android.content.Context;
import android.util.Log;

import java.io.File;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.app.configuration.AppLifecycleCallback;
import top.niunaijun.blackbox.app.configuration.ClientConfiguration;

public final class BlackBoxPrototypeApplication extends Application {
    private static final String TAG = "BlackBoxPrototype";
    private static volatile String initializationFailure = "BlackBox runtime has not initialized";

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        try {
            BlackBoxCore core = BlackBoxCore.get();
            core.closeCodeInit();
            core.onBeforeMainApplicationAttach(this, base);
            core.doAttachBaseContext(base, new ClientConfiguration() {
                @Override
                public String getHostPackageName() {
                    return base.getPackageName();
                }

                @Override
                public boolean isEnableDaemonService() {
                    return true;
                }

                @Override
                public boolean isUseVpnNetwork() {
                    return false;
                }

                @Override
                public boolean isHideRoot() {
                    return false;
                }

                @Override
                public boolean isDisableFlagSecure() {
                    return false;
                }

                @Override
                public boolean requestInstallPackage(File file, int userId) {
                    return false;
                }

                @Override
                public String getLogSenderChatId() {
                    return "";
                }
            });
            core.addAppLifecycleCallback(new AppLifecycleCallback() {
                @Override
                public boolean onStoragePermissionNeeded(String packageName, int userId) {
                    Log.w(TAG, "Continuing without broad storage access for guest: " + packageName);
                    return false;
                }
            });
            core.onAfterMainApplicationAttach(this, base);
            initializationFailure = null;
        } catch (Throwable error) {
            initializationFailure = error.getClass().getSimpleName() + ": " + String.valueOf(error.getMessage());
            Log.e(TAG, "BlackBox attach bootstrap failed", error);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        if (initializationFailure != null) {
            return;
        }
        try {
            BlackBoxCore core = BlackBoxCore.get();
            core.doCreate();
            if (!core.areServicesAvailable()) {
                throw new IllegalStateException("BlackBox services did not become available");
            }
            initializationFailure = null;
        } catch (Throwable error) {
            initializationFailure = error.getClass().getSimpleName() + ": " + String.valueOf(error.getMessage());
            Log.e(TAG, "BlackBox create bootstrap failed", error);
        }
    }

    public static boolean isRuntimeReady() {
        return initializationFailure == null;
    }

    public static String getInitializationFailure() {
        return initializationFailure == null ? "" : initializationFailure;
    }
}
