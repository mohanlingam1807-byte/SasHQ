package com.mohan.sashq.features.updater.models

import android.content.Context
import android.util.Log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

import com.mohan.sashq.domain.updater.UpdateInfo
import com.mohan.sashq.domain.updater.UpdateManager

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

import java.io.File

class UpdateViewModel(
    context: Context
) : ViewModel() {

    companion object {
        private const val TAG = "SasHQ_UPDATER"
    }

    private val appContext = context.applicationContext

    private val updateManager = UpdateManager(appContext)

    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate
    )

    private val _updateState =
        MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)

    val updateState: StateFlow<UpdateUiState> =
        _updateState.asStateFlow()

    private var availableUpdate: UpdateInfo? = null

    private var downloadedApk: File? = null

    val currentVersion: String
        get() = try {

            appContext.packageManager
                .getPackageInfo(appContext.packageName, 0)
                .versionName ?: "Unknown"

        } catch (exception: Exception) {

            Log.e(TAG, "Unable to read installed version", exception)

            "Unknown"
        }

    // CHECK FOR UPDATES

    fun checkForUpdates() {

        if (_updateState.value is UpdateUiState.Checking ||
            _updateState.value is UpdateUiState.Downloading
        ) {
            Log.d(TAG, "Update check skipped: operation already running")
            return
        }

        scope.launch {

            _updateState.value = UpdateUiState.Checking

            Log.d(TAG, "Starting GitHub update check")
            Log.d(TAG, "Installed version: $currentVersion")

            try {

                val update = updateManager.checkForUpdate()

                if (update == null) {

                    Log.d(
                        TAG,
                        "GitHub check successful: No new update available"
                    )

                    availableUpdate = null

                    _updateState.value =
                        UpdateUiState.UpToDate

                } else {

                    Log.d(
                        TAG,
                        "New release detected: ${update.versionName}"
                    )

                    Log.d(
                        TAG,
                        "Release versionCode: ${update.versionCode}"
                    )

                    Log.d(
                        TAG,
                        "Release URL: ${update.releaseUrl}"
                    )

                    availableUpdate = update

                    _updateState.value =
                        UpdateUiState.Available(update)
                }

            } catch (exception: Exception) {

                Log.e(
                    TAG,
                    "GitHub update check failed",
                    exception
                )

                _updateState.value = UpdateUiState.Error(
                    exception.message
                        ?: "Unable to check for updates"
                )
            }
        }
    }

    // DOWNLOAD AND VERIFY UPDATE

    fun downloadUpdate(updateInfo: UpdateInfo) {

        if (_updateState.value is UpdateUiState.Downloading) {
            Log.d(TAG, "Download already running")
            return
        }

        scope.launch {

            try {

                Log.d(
                    TAG,
                    "Starting APK download: ${updateInfo.versionName}"
                )

                _updateState.value =
                    UpdateUiState.Downloading(0)

                val apkFile =
                    updateManager.downloadAndVerifyUpdate(
                        updateInfo = updateInfo,

                        onProgress = { progress ->

                            _updateState.value =
                                UpdateUiState.Downloading(progress)

                            Log.d(
                                TAG,
                                "Download progress: $progress%"
                            )
                        }
                    )

                downloadedApk = apkFile

                Log.d(TAG, "APK downloaded successfully")
                Log.d(TAG, "APK path: ${apkFile.absolutePath}")
                Log.d(TAG, "APK size: ${apkFile.length()} bytes")
                Log.d(TAG, "APK signature verification passed")

                _updateState.value =
                    UpdateUiState.Downloaded(
                        apkPath = apkFile.absolutePath
                    )

            } catch (exception: Exception) {

                Log.e(
                    TAG,
                    "APK download or verification failed",
                    exception
                )

                _updateState.value = UpdateUiState.Error(
                    exception.message
                        ?: "APK download failed"
                )
            }
        }
    }

    // INSTALL VERIFIED UPDATE

    fun installUpdate() {

        val apkFile = downloadedApk

        if (apkFile == null || !apkFile.exists()) {

            Log.e(TAG, "Downloaded APK does not exist")

            _updateState.value = UpdateUiState.Error(
                "Downloaded APK not found. Please download again."
            )

            return
        }

        try {

            Log.d(TAG, "Preparing APK installation")

            if (!updateManager.canInstallPackages()) {

                Log.d(
                    TAG,
                    "Install permission required. Opening Android settings"
                )

                updateManager.requestInstallPermission()

                return
            }

            _updateState.value = UpdateUiState.Installing

            Log.d(TAG, "Launching Android package installer")

            updateManager.installUpdate(apkFile)

        } catch (exception: Exception) {

            Log.e(
                TAG,
                "APK installation failed",
                exception
            )

            _updateState.value = UpdateUiState.Error(
                exception.message
                    ?: "Unable to install update"
            )
        }
    }

    // CLEANUP

    override fun onCleared() {

        Log.d(TAG, "UpdateViewModel cleared")

        scope.cancel()

        super.onCleared()
    }

    // VIEWMODEL FACTORY

    class Factory(
        private val context: Context
    ) : ViewModelProvider.Factory {

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>
        ): T {

            if (
                modelClass.isAssignableFrom(
                    UpdateViewModel::class.java
                )
            ) {
                return UpdateViewModel(context) as T
            }

            throw IllegalArgumentException(
                "Unknown ViewModel class: ${modelClass.name}"
            )
        }
    }
}