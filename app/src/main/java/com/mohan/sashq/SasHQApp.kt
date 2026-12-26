
package com.mohan.sashq

import android.util.Log

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel

import kotlinx.coroutines.launch

import com.mohan.sashq.domain.engine.SasHQEngine
import com.mohan.sashq.domain.updater.UpdateInfo
import com.mohan.sashq.features.fetcher.models.FetcherReportState
import com.mohan.sashq.features.updater.components.UpdatePromptDialog
import com.mohan.sashq.features.updater.models.UpdateUiState
import com.mohan.sashq.features.updater.models.UpdateViewModel
import com.mohan.sashq.main.layout.MainLayout
import com.mohan.sashq.navigation.SasHQNavigation
import com.mohan.sashq.ui.theme.SasHQColors

@Composable
fun SasHQApp(
    engine: SasHQEngine,
    startMonitoring: () -> Unit,
    stopMonitoring: () -> Unit
) {

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // LOGIN POPUP STATE

    var showSastraLoginPanel by remember {
        mutableStateOf(false)
    }

    // UPDATE VIEW MODEL

    val updateViewModel: UpdateViewModel = viewModel(
        factory = UpdateViewModel.Factory(context)
    )

    val updateState by updateViewModel.updateState.collectAsState()

    var detectedUpdate by remember {
        mutableStateOf<UpdateInfo?>(null)
    }

    var showUpdateDialog by remember {
        mutableStateOf(false)
    }

    // CHECK APPLICATION UPDATES

    LaunchedEffect(Unit) {

        Log.d(
            "SasHQ_UPDATER",
            "Checking GitHub for application updates"
        )

        updateViewModel.checkForUpdates()
    }

    // UPDATE STATE OBSERVER

    LaunchedEffect(updateState) {

        when (val state = updateState) {

            is UpdateUiState.Available -> {
                detectedUpdate = state.updateInfo
                showUpdateDialog = true
            }

            is UpdateUiState.Downloading -> {
                Log.d(
                    "SasHQ_UPDATER",
                    "Download progress: ${state.progress}%"
                )
            }

            is UpdateUiState.Downloaded -> {
                Log.d(
                    "SasHQ_UPDATER",
                    "APK downloaded and verified"
                )
            }

            is UpdateUiState.Installing -> {
                Log.d(
                    "SasHQ_UPDATER",
                    "Opening Android installer"
                )
            }

            is UpdateUiState.Error -> {
                Log.e(
                    "SasHQ_UPDATER",
                    "Update error: ${state.message}"
                )
            }

            else -> Unit
        }
    }

    // ENGINE STATE

    val engineEnabled by produceState<Boolean?>(
        initialValue = null,
        key1 = engine
    ) {

        engine.isEngineEnabled.collect { enabled ->
            value = enabled
        }
    }

    // FETCHER REPORT

    val report by engine.fetcherReport.collectAsState(
        initial = FetcherReportState()
    )

    // PAGE NAVIGATION

    var selectedPage by remember {
        mutableStateOf("Home")
    }

    // ENGINE MONITORING

    LaunchedEffect(engineEnabled) {

        when (engineEnabled) {

            true -> {
                Log.d(
                    "SasHQ_STARTUP",
                    "Saved monitoring state ON"
                )

                startMonitoring()
            }

            false -> {
                Log.d(
                    "SasHQ_STARTUP",
                    "Saved monitoring state OFF"
                )

                stopMonitoring()
            }

            null -> {
                Log.d(
                    "SasHQ_STARTUP",
                    "Waiting for engine state"
                )
            }
        }
    }

    // ANDROID BACK HANDLING

    BackHandler(
        enabled = !showSastraLoginPanel &&
                selectedPage != "Home"
    ) {
        selectedPage = "Home"
    }

    // SHARED ENGINE TOGGLE CALLBACK

    val toggleEngine: () -> Unit = {
        val newState = !(engineEnabled ?: false)

        Log.d(
            "SasHQ_ENGINE",
            "Engine toggle requested: $newState"
        )

        coroutineScope.launch {
            engine.setMasterEnabled(newState)
        }
    }

    // MAIN APPLICATION LAYOUT

    MainLayout(
        engineEnabled = engineEnabled == true,
        selectedPage = selectedPage,

        onEngineToggle = toggleEngine,

        onSettingsClick = {
            selectedPage = "Settings"
        },

        // MANUAL LOGIN BUTTON

        onLoginClick = {
            showSastraLoginPanel = true
        },

        showLoginPanel = showSastraLoginPanel,

        onLoginDismiss = {
            showSastraLoginPanel = false
        },

        onPageSelected = {
            selectedPage = it
        },

        onSastraLoginSuccess = {

            selectedPage = "Home"

            Log.d(
                "SasHQ_AUTH",
                "SASTRA authentication successful"
            )
        }

    ) {

        // APPLICATION NAVIGATION

        SasHQNavigation(
            selectedPage = selectedPage,
            engine = engine,
            engineEnabled = engineEnabled == true,
            report = report,

            // IMPORTANT: PASS ENGINE CALLBACK TO NAVIGATION
            onEngineToggle = toggleEngine,

            onNavigate = {
                selectedPage = it
            },

            onClearLogs = {

                coroutineScope.launch {

                    engine.clearAllLogs()

                    Log.d(
                        "SasHQ_LOGS",
                        "All fetch logs cleared"
                    )
                }
            }
        )
    }

    // APPLICATION UPDATE POPUP

    val updateInfo = detectedUpdate

    if (showUpdateDialog && updateInfo != null) {

        val isDownloading =
            updateState is UpdateUiState.Downloading

        val isDownloaded =
            updateState is UpdateUiState.Downloaded

        val isInstalling =
            updateState is UpdateUiState.Installing

        val downloadProgress =
            (updateState as? UpdateUiState.Downloading)?.progress ?: 0

        UpdatePromptDialog(
            updateInfo = updateInfo,
            colors = SasHQColors.Dark,

            isDownloading = isDownloading,
            isDownloaded = isDownloaded,
            isInstalling = isInstalling,

            downloadProgress = downloadProgress,

            onUpdate = {

                when (updateState) {

                    is UpdateUiState.Available,
                    is UpdateUiState.Error -> {
                        updateViewModel.downloadUpdate(updateInfo)
                    }

                    is UpdateUiState.Downloaded -> {
                        updateViewModel.installUpdate()
                    }

                    else -> Unit
                }
            },

            onLater = {
                showUpdateDialog = false
            }
        )
    }
}
