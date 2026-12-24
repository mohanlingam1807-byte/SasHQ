package com.mohan.sashq.features.fetcher.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.mohan.sashq.ui.theme.SasHQPalette
import com.mohan.sashq.features.fetcher.models.FetcherReportState
import com.mohan.sashq.features.fetcher.models.FetchEventType
import com.mohan.sashq.features.fetcher.components.*

@Composable
fun NotificationSettingsScreen(
    colors: SasHQPalette,
    engineEnabled: Boolean,
    report: FetcherReportState,
    onOpenUpdates: () -> Unit = {},
    onOpenFailures: () -> Unit = {},
    onClearLogs: () -> Unit = {}
) {

    // Count academic updates.
    val updateCount = report.logs.count {
        it.eventType == FetchEventType.UPDATED
    }

    // Count failed fetches.
    val failureCount = report.logs.count {
        it.eventType == FetchEventType.FAILED
    }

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

        // PAGE TITLE

        Text(
            text = "Notification Report",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )

        Text(
            text = "Fetcher Activity â€¢ Logs â€¢ Updates â€¢ Failures",
            fontSize = 12.sp,
            color = colors.textSecondary
        )

        // NAVIGATION CARDS

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Box(
                Modifier.weight(1f)
            ) {

                ReportNavigationCard(
                    title = "Updates",
                    subtitle = "View update logs",
                    count = updateCount,
                    isFailure = false,
                    onClick = onOpenUpdates
                )
            }

            Box(
                Modifier.weight(1f)
            ) {

                ReportNavigationCard(
                    title = "Failed Reports",
                    subtitle = "View failed fetches",
                    count = failureCount,
                    isFailure = true,
                    onClick = onOpenFailures
                )
            }
        }

        // FETCHER STATUS

        FetcherStatusCard(
            engineEnabled = engineEnabled,
            status = report.status,
            nextFetchTime = report.nextFetchTimeIst
        )

        // FETCH LOGS + CLEAR ALL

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

