package com.mohan.sashq.domain.updater

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.security.MessageDigest

class ApkSignatureVerifier(
    private val context: Context
) {

    companion object {
        private const val EXPECTED_SHA256 =
            "b3cabc90e9c76a143047e0bd847a90405061a6218fa71ab9de1c1186787f86c1"
    }

    fun verify(apkFile: File): Boolean {
        if (!apkFile.exists() || !apkFile.isFile) {
            return false
        }

        return try {
            val packageInfo =
                if (Build.VERSION.SDK_INT >= 28) {
                    context.packageManager.getPackageArchiveInfo(
                        apkFile.absolutePath,
                        PackageManager.GET_SIGNING_CERTIFICATES
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageArchiveInfo(
                        apkFile.absolutePath,
                        PackageManager.GET_SIGNATURES
                    )
                } ?: return false

            val signatures =
                if (Build.VERSION.SDK_INT >= 28) {
                    packageInfo.signingInfo
                        ?.apkContentsSigners
                } else {
                    @Suppress("DEPRECATION")
                    packageInfo.signatures
                } ?: return false

            signatures.any { signature ->
                val digest = MessageDigest
                    .getInstance("SHA-256")
                    .digest(signature.toByteArray())

                val actual = digest.joinToString("") {
                    "%02x".format(it)
                }

                actual.equals(EXPECTED_SHA256, ignoreCase = true)
            }

        } catch (exception: Exception) {
            false
        }
    }
}