
package com.mohan.sashq

import android.util.Log

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.*
import kotlinx.coroutines.launch

import com.mohan.sashq.domain.engine.SasHQEngine
import com.mohan.sashq.features.fetcher.models.FetcherReportState
import com.mohan.sashq.main.layout.MainLayout
import com.mohan.sashq.navigation.SasHQNavigation

@Composable
fun SasHQApp(
    engine: SasHQEngine,
    startMonitoring: () -> Unit,
    stopMonitoring: () -> Unit
) {

    // LOAD ENGINE STATE

    val engineEnabled by produceState<Boolean?>(
        initialValue = null,
        key1 = engine
    ) {
        engine.isEngineEnabled.collect { enabled ->
            value = enabled
        }
    }

    // COLLECT FETCHER REPORT

    val report by engine.fetcherReport.collectAsState(
        initial = FetcherReportState()
    )

    val coroutineScope = rememberCoroutineScope()

    // CURRENT PAGE

    var selectedPage by remember {
        mutableStateOf("Home")
    }

    // SYNCHRONIZE MONITORING SERVICE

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

    // BACK BUTTON

    BackHandler(
        enabled = selectedPage != "Home"
    ) {
        selectedPage = "Home"
    }

    // MAIN APPLICATION LAYOUT

    MainLayout(
        engineEnabled = engineEnabled == true,
        selectedPage = selectedPage,

        onEngineToggle = {

            val newState = !(engineEnabled ?: false)

            coroutineScope.launch {
                engine.setMasterEnabled(newState)
            }
        },

        onSettingsClick = {
            selectedPage = "Settings"
        },

        onPageSelected = {
            selectedPage = it
        }

    ) { currentEngineEnabled, toggleEngine ->

        // APPLICATION NAVIGATION

        SasHQNavigation(
            selectedPage = selectedPage,
            engine = engine,
            engineEnabled = currentEngineEnabled,
            report = report,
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
}
