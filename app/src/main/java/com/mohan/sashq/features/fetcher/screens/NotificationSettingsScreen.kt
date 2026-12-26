
package com.mohan.sashq.features.fetcher.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

import com.mohan.sashq.ui.theme.SasHQPalette
import com.mohan.sashq.features.fetcher.models.FetcherReportState
import com.mohan.sashq.features.fetcher.components.*

@Composable
fun NotificationSettingsScreen(
    colors: SasHQPalette,
    engineEnabled: Boolean,
    report: FetcherReportState,
    onEngineToggle: () -> Unit = {},
    onOpenUpdates: () -> Unit = {},
    onOpenFailures: () -> Unit = {},
    onClearLogs: () -> Unit = {}
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = 18.dp,
                vertical = 18.dp
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // FETCHER STATUS
        FetcherStatusCard(
            engineEnabled = engineEnabled,
            status = report.status,
            nextFetchTime = report.nextFetchTimeIst,
            onEngineToggle = onEngineToggle
        )

        // FETCH LOGS
        FetchLogCard(
            logs = report.logs,
            onClearAll = onClearLogs
        )

        // MONITORING SCHEDULE
        report.schedule?.let { schedule ->
            MonitoringScheduleCard(
                schedule = schedule
            )
        }

        Spacer(Modifier.height(12.dp))
    }
}
