package com.tiptip.andersaucy.tipcalculator;

import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.content.pm.PackageInfoCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.io.FileInputStream;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class AppUpdateManager {
    private static final String PREFERENCES = "app_updates";
    private static final String DOWNLOAD_ID = "download_id";
    private static final String DOWNLOAD_FILE = "download_file";
    private static final String DOWNLOAD_DIGEST = "download_digest";
    private static final String DOWNLOAD_SIZE = "download_size";
    private static final String LAST_CHECK = "last_check";
    private static final long AUTO_CHECK_INTERVAL = 24L * 60L * 60L * 1000L;

    private final AppCompatActivity activity;
    private final Button updateButton;
    private final TextView updateStatus;
    private final SharedPreferences preferences;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final int installedVersionCode;
    private final String installedVersionName;
    private boolean receiverRegistered;
    private boolean installSettingsOpened;
    private boolean verifyingDownload;

    private final BroadcastReceiver downloadReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            long expectedId = preferences.getLong(DOWNLOAD_ID, -1);
            long completedId = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -2);
            if (expectedId == completedId) verifyCompletedDownload(expectedId);
        }
    };

    AppUpdateManager(AppCompatActivity activity, Button updateButton, TextView updateStatus) {
        this.activity = activity;
        this.updateButton = updateButton;
        this.updateStatus = updateStatus;
        this.preferences = activity.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);

        int code = 0;
        String name = "";
        try {
            PackageInfo info = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
            code = (int) PackageInfoCompat.getLongVersionCode(info);
            name = info.versionName == null ? "" : info.versionName;
        } catch (Exception ignored) {
        }
        installedVersionCode = code;
        installedVersionName = name;
    }

    void start() {
        ContextCompat.registerReceiver(activity, downloadReceiver,
                new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                ContextCompat.RECEIVER_NOT_EXPORTED);
        receiverRegistered = true;
        showInstalledVersion();
        updateButton.setOnClickListener(view -> checkForUpdates(true));

        long elapsed = System.currentTimeMillis() - preferences.getLong(LAST_CHECK, 0);
        if (elapsed >= AUTO_CHECK_INTERVAL) checkForUpdates(false);
    }

    void onResume() {
        long downloadId = preferences.getLong(DOWNLOAD_ID, -1);
        if (downloadId != -1) verifyCompletedDownload(downloadId);
    }

    void destroy() {
        if (receiverRegistered) activity.unregisterReceiver(downloadReceiver);
        executor.shutdownNow();
    }

    private void checkForUpdates(boolean userInitiated) {
        updateButton.setEnabled(false);
        updateStatus.setText(R.string.checking_for_updates);
        executor.execute(() -> {
            try {
                UpdateRelease release = GitHubUpdateClient.fetchLatestRelease();
                preferences.edit().putLong(LAST_CHECK, System.currentTimeMillis()).apply();
                activity.runOnUiThread(() -> showRelease(release, userInitiated));
            } catch (Exception exception) {
                activity.runOnUiThread(() -> {
                    updateButton.setEnabled(true);
                    updateButton.setText(R.string.check_updates);
                    if (userInitiated) {
                        updateStatus.setText(activity.getString(
                                R.string.update_check_failed, friendlyMessage(exception)));
                    } else {
                        showInstalledVersion();
                    }
                });
            }
        });
    }

    private void showRelease(UpdateRelease release, boolean userInitiated) {
        updateButton.setEnabled(true);
        if (release.versionCode <= installedVersionCode) {
            showInstalledVersion();
            updateButton.setText(R.string.check_updates);
            if (userInitiated) Toast.makeText(activity, R.string.already_up_to_date, Toast.LENGTH_SHORT).show();
            return;
        }

        updateStatus.setText(activity.getString(R.string.update_available,
                installedVersionName, release.tagName));
        updateButton.setText(activity.getString(R.string.install_update, release.tagName));
        updateButton.setOnClickListener(view -> confirmDownload(release));
        if (!userInitiated) confirmDownload(release);
    }

    private void confirmDownload(UpdateRelease release) {
        String notes = release.releaseNotes.trim();
        if (notes.length() > 500) notes = notes.substring(0, 500) + "…";
        if (notes.isEmpty()) notes = activity.getString(R.string.update_no_notes);

        new MaterialAlertDialogBuilder(activity)
                .setTitle(activity.getString(R.string.update_dialog_title, release.tagName))
                .setMessage(notes)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.download_update,
                        (dialog, which) -> download(release))
                .show();
    }

    private void download(UpdateRelease release) {
        if (!release.digest.startsWith("sha256:")) {
            updateStatus.setText(R.string.update_missing_digest);
            return;
        }

        File downloads = activity.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        if (downloads == null) {
            updateStatus.setText(R.string.update_storage_unavailable);
            return;
        }
        String safeName = "TipCalcApp-" + release.versionCode + ".apk";
        File destination = new File(downloads, safeName);
        if (destination.exists() && !destination.delete()) {
            updateStatus.setText(R.string.update_storage_unavailable);
            return;
        }

        DownloadManager.Request request = new DownloadManager.Request(Uri.parse(release.downloadUrl))
                .setTitle(activity.getString(R.string.downloading_update, release.tagName))
                .setDescription(release.assetName)
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setAllowedOverMetered(true)
                .setDestinationInExternalFilesDir(activity, Environment.DIRECTORY_DOWNLOADS, safeName);
        DownloadManager manager = (DownloadManager) activity.getSystemService(Context.DOWNLOAD_SERVICE);
        long id = manager.enqueue(request);
        preferences.edit()
                .putLong(DOWNLOAD_ID, id)
                .putString(DOWNLOAD_FILE, safeName)
                .putString(DOWNLOAD_DIGEST, release.digest)
                .putLong(DOWNLOAD_SIZE, release.size)
                .apply();
        updateButton.setEnabled(false);
        updateStatus.setText(activity.getString(R.string.downloading_update, release.tagName));
    }

    private void verifyCompletedDownload(long downloadId) {
        if (verifyingDownload) return;
        DownloadManager manager = (DownloadManager) activity.getSystemService(Context.DOWNLOAD_SERVICE);
        try (android.database.Cursor cursor = manager.query(
                new DownloadManager.Query().setFilterById(downloadId))) {
            if (cursor == null || !cursor.moveToFirst()) return;
            int status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
            if (status == DownloadManager.STATUS_PENDING || status == DownloadManager.STATUS_RUNNING
                    || status == DownloadManager.STATUS_PAUSED) return;
            if (status != DownloadManager.STATUS_SUCCESSFUL) {
                clearPendingDownload();
                updateButton.setEnabled(true);
                updateStatus.setText(R.string.update_download_failed);
                return;
            }
        }

        String fileName = preferences.getString(DOWNLOAD_FILE, "");
        String digest = preferences.getString(DOWNLOAD_DIGEST, "");
        long expectedSize = preferences.getLong(DOWNLOAD_SIZE, -1);
        File directory = activity.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        File file = directory == null ? null : new File(directory, fileName);
        verifyingDownload = true;
        executor.execute(() -> {
            boolean valid = file != null && file.isFile()
                    && (expectedSize < 0 || file.length() == expectedSize)
                    && digest.equalsIgnoreCase("sha256:" + sha256(file));
            activity.runOnUiThread(() -> {
                if (!valid) {
                    verifyingDownload = false;
                    if (file != null) file.delete();
                    clearPendingDownload();
                    updateButton.setEnabled(true);
                    updateStatus.setText(R.string.update_verification_failed);
                    return;
                }
                verifyingDownload = false;
                requestInstall(file);
            });
        });
    }

    private void requestInstall(File apk) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && !activity.getPackageManager().canRequestPackageInstalls()) {
            updateStatus.setText(R.string.allow_updates_from_app);
            if (!installSettingsOpened) {
                installSettingsOpened = true;
                Intent settings = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + activity.getPackageName()));
                activity.startActivity(settings);
            }
            return;
        }

        installSettingsOpened = false;
        clearPendingDownload();
        Uri uri = FileProvider.getUriForFile(activity,
                activity.getPackageName() + ".fileprovider", apk);
        Intent install = new Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        activity.startActivity(install);
    }

    private void showInstalledVersion() {
        updateStatus.setText(activity.getString(R.string.installed_version, installedVersionName));
        updateButton.setEnabled(true);
    }

    private void clearPendingDownload() {
        preferences.edit()
                .remove(DOWNLOAD_ID)
                .remove(DOWNLOAD_FILE)
                .remove(DOWNLOAD_DIGEST)
                .remove(DOWNLOAD_SIZE)
                .apply();
    }

    private static String sha256(File file) {
        try (FileInputStream input = new FileInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[32 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) digest.update(buffer, 0, count);
            StringBuilder hex = new StringBuilder();
            for (byte value : digest.digest()) hex.append(String.format(Locale.US, "%02x", value));
            return hex.toString();
        } catch (Exception exception) {
            return "";
        }
    }

    private String friendlyMessage(Exception exception) {
        String message = exception.getMessage();
        if (message == null || message.trim().isEmpty()) return activity.getString(R.string.network_error);
        return message;
    }
}
