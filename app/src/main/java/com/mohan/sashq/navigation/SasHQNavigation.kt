package com.mohan.sashq.navigation

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier

import com.mohan.sashq.domain.engine.SasHQEngine
import com.mohan.sashq.features.fetcher.screens.NotificationSettingsScreen
import com.mohan.sashq.features.fetcher.models.FetcherReportState
import com.mohan.sashq.features.dashboard.DashboardRoute
import com.mohan.sashq.ui.theme.SasHQColors

@Composable
fun SasHQNavigation(
    selectedPage: String,
    engine: SasHQEngine,
    engineEnabled: Boolean,
    report: FetcherReportState,
    onEngineToggle: () -> Unit,
    onNavigate: (String) -> Unit,
    onClearLogs: () -> Unit
) {

    val colors = SasHQColors.Dark

    Box(
        modifier = Modifier.fillMaxSize()
    ) {

        when (selectedPage) {

            "Home" -> {
                DashboardRoute()
            }

            "Settings" -> {

                NotificationSettingsScreen(
                    colors = colors,
                    engineEnabled = engineEnabled,
                    report = report,

                    // Pass the actual engine callback
                    onEngineToggle = onEngineToggle,

                    onOpenUpdates = {
                        onNavigate("Updates")
                    },

                    onOpenFailures = {
                        onNavigate("Fetch")
                    },

                    onClearLogs = onClearLogs
                )
            }

            "Updates" -> {
                // Academic updates page
            }

            "Fetch" -> {
                // Fetch details page
            }
        }
    }
}
