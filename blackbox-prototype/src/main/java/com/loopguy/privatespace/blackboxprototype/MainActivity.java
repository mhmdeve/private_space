package com.loopguy.privatespace.blackboxprototype;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;


import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.entity.pm.InstallResult;

public final class MainActivity extends Activity {
    private static final int GUEST_USER_ID = 0;
    private static final int REQUEST_APK = 4101;

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private TextView status;
    private LinearLayout guestList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildScreen();
        if (BlackBoxPrototypeApplication.isRuntimeReady()) {
            status.setText("BlackBox runtime initialized. Guest user: 0.");
            refreshGuests();
        } else {
            status.setText("Runtime initialization failed: " +
                    BlackBoxPrototypeApplication.getInitializationFailure());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (guestList != null && BlackBoxPrototypeApplication.isRuntimeReady()) {
            refreshGuests();
        }
    }

    private void buildScreen() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(20);
        page.setPadding(padding, padding, padding, padding);

        TextView title = new TextView(this);
        title.setText("BlackBox integration prototype");
        title.setTextSize(22);
        page.addView(title);

        TextView disclosure = new TextView(this);
        disclosure.setText("Separate test app — the main Private Space app still uses its existing fallback. " +
                "APK import uses the Android document picker. All files access is not requested; " +
                "some guest apps may not work without shared-storage access.");
        disclosure.setTextSize(14);
        page.addView(disclosure);

        Button importButton = new Button(this);
        importButton.setText("Import APK into virtual space");
        importButton.setOnClickListener(v -> {
            if (!BlackBoxPrototypeApplication.isRuntimeReady()) {
                status.setText("BlackBox runtime is not ready.");
                return;
            }
            Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            picker.addCategory(Intent.CATEGORY_OPENABLE);
            picker.setType("application/vnd.android.package-archive");
            picker.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(picker, REQUEST_APK);
        });
        page.addView(importButton);

        status = new TextView(this);
        status.setTextSize(14);
        page.addView(status);

        TextView guestHeading = new TextView(this);
        guestHeading.setText("Virtual apps");
        guestHeading.setTextSize(18);
        page.addView(guestHeading);

        ScrollView scroll = new ScrollView(this);
        guestList = new LinearLayout(this);
        guestList.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(guestList);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(page);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_APK && resultCode == RESULT_OK && data != null) {
            onApkSelected(data.getData());
        }
    }

    private void onApkSelected(Uri uri) {
        if (uri == null) {
            status.setText("APK selection cancelled.");
            return;
        }
        try {
            getContentResolver().takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException ignored) {
            // The current picker grant remains usable for this import attempt.
        }
        status.setText("Importing selected APK…");
        worker.execute(() -> {
            try {
                InstallResult result = BlackBoxCore.get().installPackageAsUser(uri, GUEST_USER_ID);
                runOnUiThread(() -> {
                    if (result.success) {
                        status.setText("Imported: " + result.packageName);
                        refreshGuests();
                    } else {
                        status.setText("Import failed: " + result.msg);
                    }
                });
            } catch (Throwable error) {
                runOnUiThread(() -> status.setText("Import error: " + error.getClass().getSimpleName() +
                        ": " + String.valueOf(error.getMessage())));
            }
        });
    }

    private void refreshGuests() {
        if (!BlackBoxPrototypeApplication.isRuntimeReady()) {
            return;
        }
        worker.execute(() -> {
            try {
                List<PackageInfo> installed = BlackBoxCore.get().getInstalledPackages(0, GUEST_USER_ID);
                List<String> packageNames = new ArrayList<>();
                if (installed != null) {
                    for (PackageInfo info : installed) {
                        if (info != null && info.packageName != null &&
                                !info.packageName.equals(getPackageName())) {
                            packageNames.add(info.packageName);
                        }
                    }
                }
                Collections.sort(packageNames);
                runOnUiThread(() -> renderGuests(packageNames));
            } catch (Throwable error) {
                runOnUiThread(() -> status.setText("Could not read virtual app list: " +
                        error.getClass().getSimpleName() + ": " + String.valueOf(error.getMessage())));
            }
        });
    }

    private void renderGuests(List<String> packageNames) {
        guestList.removeAllViews();
        if (packageNames.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No virtual apps installed yet. Import a single APK to begin.");
            guestList.addView(empty);
            return;
        }
        for (String packageName : packageNames) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0, dp(8), 0, dp(8));

            TextView name = new TextView(this);
            name.setText(packageName);
            name.setTextSize(15);
            row.addView(name);

            LinearLayout actions = new LinearLayout(this);
            Button launch = new Button(this);
            launch.setText("Launch");
            launch.setOnClickListener(v -> runGuestAction(packageName, true));
            actions.addView(launch);

            Button stop = new Button(this);
            stop.setText("Stop");
            stop.setOnClickListener(v -> runGuestAction(packageName, false));
            actions.addView(stop);

            row.addView(actions);
            guestList.addView(row);
        }
    }

    private void runGuestAction(String packageName, boolean launch) {
        status.setText((launch ? "Launching " : "Stopping ") + packageName + "…");
        worker.execute(() -> {
            try {
                if (launch) {
                    boolean started = BlackBoxCore.get().launchApk(packageName, GUEST_USER_ID);
                    runOnUiThread(() -> status.setText(started
                            ? "Launch requested for " + packageName
                            : "BlackBox could not launch " + packageName));
                } else {
                    BlackBoxCore.get().stopPackage(packageName, GUEST_USER_ID);
                    runOnUiThread(() -> status.setText("Stop requested for " + packageName));
                }
            } catch (Throwable error) {
                runOnUiThread(() -> status.setText("Guest action failed: " +
                        error.getClass().getSimpleName() + ": " + String.valueOf(error.getMessage())));
            }
        });
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }
}
