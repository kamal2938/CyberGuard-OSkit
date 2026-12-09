package com.example.domain

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.example.MainActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

object InAppUpdateManager {

    const val EXTRA_OPEN_IN_APP_UPDATER = "extra_open_in_app_updater"
    const val EXTRA_AUTO_START_DOWNLOAD = "extra_auto_start_download"

    private const val CHANNEL_ID = "cyberguard_app_updates"
    private const val CHANNEL_NAME = "App Updates"
    private const val NOTIFICATION_ID = 4109

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build()
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "In-app CyberGuard update alerts and download progress"
                    enableVibration(true)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun buildOpenUpdaterPendingIntent(
        context: Context,
        autoStartDownload: Boolean
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_IN_APP_UPDATER, true)
            putExtra(EXTRA_AUTO_START_DOWNLOAD, autoStartDownload)
        }
        return PendingIntent.getActivity(
            context,
            if (autoStartDownload) 4110 else 4111,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    @SuppressLint("MissingPermission")
    fun postUpdateAvailableNotification(context: Context, release: AppReleaseConfig): Boolean {
        if (!canPostNotifications(context)) return false
        ensureNotificationChannel(context)

        val contentIntent = buildOpenUpdaterPendingIntent(context, autoStartDownload = true)
        val notesSuffix = release.releaseNotes.trim().takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("CyberGuard Update v${release.latestVersionName} Ready")
            .setContentText("Tap to download (0–100%) and install inside the app$notesSuffix")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "New version v${release.latestVersionName} (Code ${release.latestVersionCode}) is ready.$notesSuffix\nTap to download directly inside CyberGuard (0–100%) with no browser redirect."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .addAction(
                android.R.drawable.stat_sys_download,
                "Update Now",
                contentIntent
            )
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    fun updateDownloadProgressNotification(
        context: Context,
        release: AppReleaseConfig,
        progressPct: Int,
        downloadedBytes: Long,
        totalBytes: Long
    ) {
        if (!canPostNotifications(context)) return
        ensureNotificationChannel(context)

        val safePct = progressPct.coerceIn(0, 100)
        val openIntent = buildOpenUpdaterPendingIntent(context, autoStartDownload = false)
        val sizeText = if (totalBytes > 0L) {
            "${formatBytesMb(downloadedBytes)} / ${formatBytesMb(totalBytes)} ($safePct%)"
        } else {
            "${formatBytesMb(downloadedBytes)} ($safePct%)"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Updating CyberGuard v${release.latestVersionName}...")
            .setContentText(sizeText)
            .setOnlyAlertOnce(true)
            .setOngoing(safePct < 100)
            .setProgress(100, safePct, totalBytes <= 0L && safePct == 0)
            .setContentIntent(openIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    @SuppressLint("MissingPermission")
    fun postDownloadReadyNotification(context: Context, release: AppReleaseConfig) {
        if (!canPostNotifications(context)) return
        ensureNotificationChannel(context)

        val openIntent = buildOpenUpdaterPendingIntent(context, autoStartDownload = false)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Update Downloaded (100%)")
            .setContentText("Tap to finish installing CyberGuard v${release.latestVersionName}")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setOngoing(false)
            .setContentIntent(openIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    @SuppressLint("MissingPermission")
    fun postDownloadFailedNotification(context: Context, release: AppReleaseConfig, errorMsg: String) {
        if (!canPostNotifications(context)) return
        ensureNotificationChannel(context)

        val retryIntent = buildOpenUpdaterPendingIntent(context, autoStartDownload = true)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle("Update Download Failed")
            .setContentText(errorMsg)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setOngoing(false)
            .setContentIntent(retryIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    fun clearUpdateNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }

    suspend fun downloadApkDirect(
        context: Context,
        release: AppReleaseConfig,
        onProgress: (pct: Int, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val url = release.apkDownloadUrl.trim()
        if (!RemoteDeviceControlClient.isValidDownloadUrl(url)) {
            return@withContext Result.failure(
                IllegalArgumentException("Invalid direct APK URL. Use a direct GitHub Releases .apk link.")
            )
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Remove older cached APK files to keep storage clean
        updatesDir.listFiles()?.forEach { old ->
            runCatching { old.delete() }
        }

        val safeVer = release.latestVersionName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val tempFile = File(updatesDir, "CyberGuard-EDR-v$safeVer.apk.tmp")
        val finalFile = File(updatesDir, "CyberGuard-EDR-v$safeVer.apk")

        try {
            onProgress(0, 0L, -1L)
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                .build()

            downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Download failed (HTTP ${response.code}). Check GitHub release asset link.")
                    )
                }

                val body = response.body ?: return@withContext Result.failure(
                    IllegalStateException("Server returned an empty APK response.")
                )
                val headerContentType = response.header("Content-Type").orEmpty().lowercase(Locale.US)
                val bodyContentType = body.contentType()?.toString().orEmpty().lowercase(Locale.US)
                if (headerContentType.contains("text/html") || bodyContentType.contains("text/html")) {
                    return@withContext Result.failure(
                        IllegalStateException("URL returned an HTML page instead of an APK file. Use the direct .apk asset URL.")
                    )
                }

                val totalBytes = body.contentLength()
                var downloadedBytes = 0L
                var lastReportedPct = -1
                var lastNotifyTimeMs = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(8192)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read

                            val pct = if (totalBytes > 0L) {
                                ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 99)
                            } else {
                                // Smooth asymptotic progress if server omits Content-Length
                                val approxMb = downloadedBytes / (1024f * 1024f)
                                ((approxMb / (approxMb + 8f)) * 95f).toInt().coerceIn(1, 95)
                            }

                            val now = System.currentTimeMillis()
                            if (pct != lastReportedPct || (now - lastNotifyTimeMs) >= 350L) {
                                lastReportedPct = pct
                                lastNotifyTimeMs = now
                                onProgress(pct, downloadedBytes, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }

                if (!isValidApkZipHeader(tempFile)) {
                    runCatching { tempFile.delete() }
                    return@withContext Result.failure(
                        IllegalStateException("Downloaded file is not a valid Android APK package.")
                    )
                }

                if (finalFile.exists()) {
                    finalFile.delete()
                }
                if (!tempFile.renameTo(finalFile)) {
                    tempFile.copyTo(finalFile, overwrite = true)
                    tempFile.delete()
                }

                onProgress(100, downloadedBytes, if (totalBytes > 0L) totalBytes else downloadedBytes)
                Result.success(finalFile)
            }
        } catch (ce: CancellationException) {
            runCatching { tempFile.delete() }
            throw ce
        } catch (e: Exception) {
            runCatching { tempFile.delete() }
            Result.failure(e)
        }
    }

    private fun isValidApkZipHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 1024L) return false
        return runCatching {
            FileInputStream(file).use { fis ->
                val magic = ByteArray(4)
                val count = fis.read(magic)
                count == 4 &&
                    magic[0] == 0x50.toByte() &&
                    magic[1] == 0x4B.toByte() &&
                    magic[2] == 0x03.toByte() &&
                    magic[3] == 0x04.toByte()
            }
        }.getOrDefault(false)
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun buildUnknownSourcesSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = "package:${context.packageName}".toUri()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            true
        }.getOrDefault(false)
    }

    fun formatBytesMb(bytes: Long): String {
        val mb = bytes.coerceAtLeast(0L) / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }
}
