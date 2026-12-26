
package com.mohan.sashq.navigation

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier

import com.mohan.sashq.domain.engine.SasHQEngine
import com.mohan.sashq.features.fetcher.screens.NotificationSettingsScreen
import com.mohan.sashq.features.fetcher.models.FetcherReportState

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

    Box(
        modifier = Modifier.fillMaxSize()
    ) {

        when (selectedPage) {

            "Settings" -> {

                NotificationSettingsScreen(
                    colors = com.mohan.sashq.ui.theme.SasHQColors.Dark,
                    engineEnabled = engineEnabled,
                    report = report,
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

            "Home" -> {
                // Existing home screen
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
