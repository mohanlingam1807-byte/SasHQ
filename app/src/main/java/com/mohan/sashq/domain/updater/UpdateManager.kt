package com.mohan.sashq.domain.updater

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class UpdateManager(context: Context) {

    private val appContext = context.applicationContext

    private val checker = UpdateChecker()
    private val downloader = UpdateDownloader(appContext)
    private val signatureVerifier = ApkSignatureVerifier(appContext)

    companion object {
        private const val APP_PACKAGE = "com.mohan.sashq"
        private const val FILE_PROVIDER_SUFFIX = ".fileprovider"
    }

    // STEP 1: Check GitHub for an update
    suspend fun checkForUpdate(): UpdateInfo? {
        val currentVersionCode = getCurrentVersionCode()
        return checker.checkForUpdate(currentVersionCode)
    }

    // STEP 2: Download and verify the APK
    suspend fun downloadAndVerifyUpdate(
        updateInfo: UpdateInfo,
        onProgress: (Int) -> Unit = {}
    ): File = withContext(Dispatchers.IO) {

        val apkFile = downloader.downloadUpdate(
            downloadUrl = updateInfo.apkDownloadUrl,
            onProgress = onProgress
        )

        if (!signatureVerifier.verify(apkFile)) {
            apkFile.delete()
            throw SecurityException("APK signing certificate verification failed")
        }

        val packageInfo = getApkPackageInfo(apkFile)
            ?: run {
                apkFile.delete()
                throw SecurityException("Invalid APK package")
            }

        if (packageInfo.packageName != APP_PACKAGE) {
            apkFile.delete()
            throw SecurityException("APK package name mismatch")
        }

        val downloadedVersionCode =
            if (Build.VERSION.SDK_INT >= 28) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            }

        if (downloadedVersionCode != updateInfo.versionCode.toLong()) {
            apkFile.delete()
            throw SecurityException("APK version does not match release metadata")
        }

        apkFile
    }

    // STEP 3: Check APK installation permission
    fun canInstallPackages(): Boolean {
        return Build.VERSION.SDK_INT < 26 ||
            appContext.packageManager.canRequestPackageInstalls()
    }

    // STEP 4: Request permission if necessary
    fun requestInstallPermission() {
        if (Build.VERSION.SDK_INT >= 26 && !canInstallPackages()) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            appContext.startActivity(intent)
        }
    }

    // STEP 5: Launch Android package installer
    fun installUpdate(apkFile: File) {

        require(apkFile.exists() && apkFile.isFile) {
            "Update APK does not exist"
        }

        check(signatureVerifier.verify(apkFile)) {
            "APK signature verification failed"
        }

        if (!canInstallPackages()) {
            requestInstallPermission()
            return
        }

        val apkUri = FileProvider.getUriForFile(
            appContext,
            appContext.packageName + FILE_PROVIDER_SUFFIX,
            apkFile
        )

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(
                apkUri,
                "application/vnd.android.package-archive"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        appContext.startActivity(intent)
    }

    // Read installed application version
    private suspend fun getCurrentVersionCode(): Int =
        withContext(Dispatchers.IO) {

            val packageInfo =
                if (Build.VERSION.SDK_INT >= 33) {
                    appContext.packageManager.getPackageInfo(
                        appContext.packageName,
                        PackageManager.PackageInfoFlags.of(0)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    appContext.packageManager.getPackageInfo(
                        appContext.packageName,
                        0
                    )
                }

            if (Build.VERSION.SDK_INT >= 28) {
                packageInfo.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode
            }
        }

    // Read downloaded APK metadata
    private fun getApkPackageInfo(
        apkFile: File
    ) = if (Build.VERSION.SDK_INT >= 33) {

        appContext.packageManager.getPackageArchiveInfo(
            apkFile.absolutePath,
            PackageManager.PackageInfoFlags.of(0)
        )

    } else {

        @Suppress("DEPRECATION")
        appContext.packageManager.getPackageArchiveInfo(
            apkFile.absolutePath,
            0
        )
    }
}