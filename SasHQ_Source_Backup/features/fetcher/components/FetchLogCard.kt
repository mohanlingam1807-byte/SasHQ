
package com.mohan.sashq.features.fetcher.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mohan.sashq.features.fetcher.models.FetchEventType
import com.mohan.sashq.features.fetcher.models.FetchLog

private enum class LogFilter(val label: String) {
    ALL("All Logs"),
    UPDATED("Updated"),
    SUCCESS("Success"),
    FAILED("Failed"),
    SYSTEM("System")
}

@Composable
fun FetchLogCard(
    logs: List<FetchLog>,
    onClearAll: () -> Unit
) {

    // CLEAR CONFIRMATION STATE

    var showClearConfirmation by remember {
        mutableStateOf(false)
    }

    // FILTER STATE

    var selectedFilter by remember {
        mutableStateOf(LogFilter.ALL)
    }

    var dropdownExpanded by remember {
        mutableStateOf(false)
    }

    // SORT LOGS

    val sortedLogs = remember(logs) {
        logs.sortedByDescending { it.timestamp }
    }

    // FILTER LOGS

    val filteredLogs = remember(
        sortedLogs,
        selectedFilter
    ) {

        when (selectedFilter) {

            LogFilter.ALL -> sortedLogs

            LogFilter.UPDATED ->
                sortedLogs.filter {
                    it.eventType == FetchEventType.UPDATED
                }

            LogFilter.SUCCESS ->
                sortedLogs.filter {
                    it.eventType == FetchEventType.SUCCESS
                }

            LogFilter.FAILED ->
                sortedLogs.filter {
                    it.eventType == FetchEventType.FAILED
                }

            LogFilter.SYSTEM ->
                sortedLogs.filter {
                    it.eventType in setOf(
                        FetchEventType.ENGINE_ON,
                        FetchEventType.ENGINE_OFF,
                        FetchEventType.SLEEP_MODE,
                        FetchEventType.MONITORING_RESUMED
                    )
                }
        }
    }

    // MAIN CARD

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF0C1026))
            .border(
                1.dp,
                Color(0xFF514477).copy(alpha = 0.75f),
                RoundedCornerShape(22.dp)
            )
            .padding(14.dp),

        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        // =========================================
        // HEADER
        // =========================================

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            // HEADER ICON

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        Color(0xFF6545B5).copy(alpha = 0.2f)
                    )
                    .border(
                        1.dp,
                        Color(0xFF6545B5).copy(alpha = 0.4f),
                        CircleShape
                    ),

                contentAlignment = Alignment.Center
            ) {

                Text(
                    text = "â–±",
                    color = Color(0xFFBD79FF),
                    fontSize = 29.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(12.dp))

            // HEADER TITLE

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = "All Fetch Logs",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Complete activity log of the notification fetcher",
                    color = Color(0xFFB8B8D2),
                    fontSize = 11.sp
                )
            }

            // FILTER BUTTON

            Box {

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(25.dp))
                        .border(
                            1.dp,
                            Color(0xFF9690D9),
                            RoundedCornerShape(25.dp)
                        )
                        .background(Color(0xFF151932))
                        .clickable {
                            dropdownExpanded = true
                        }
                        .padding(
                            horizontal = 10.dp,
                            vertical = 10.dp
                        ),

                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        text = "â–½",
                        color = Color(0xFFBD79FF),
                        fontSize = 15.sp
                    )

                    Spacer(Modifier.width(5.dp))

                    Text(
                        text = selectedFilter.label,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(Modifier.width(4.dp))

                    Text(
                        text = "âŒ„",
                        color = Color.White,
                        fontSize = 16.sp
                    )
                }

                DropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = {
                        dropdownExpanded = false
                    },
                    containerColor = Color(0xFF171B37)
                ) {

                    LogFilter.entries.forEach { filter ->

                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = filter.label,
                                    color = Color.White
                                )
                            },

                            onClick = {
                                selectedFilter = filter
                                dropdownExpanded = false
                            }
                        )
                    }
                }
            }
        }

        // =========================================
        // ACTIVITY TIMELINE + LOG COUNT + CLEAR ALL
        // =========================================

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = "ACTIVITY TIMELINE",
                color = Color(0xFF9295A9),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                // LOG COUNT

                Text(
                    text = "${filteredLogs.size} logs",
                    color = Color(0xFFBD79FF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.width(12.dp))

                // CLEAR ALL BUTTON

                Text(
                    text = "Clear All",
                    color = Color(0xFFFF647C),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,

                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Color(0xFFFF647C).copy(alpha = 0.12f)
                        )
                        .clickable {
                            showClearConfirmation = true
                        }
                        .padding(
                            horizontal = 9.dp,
                            vertical = 7.dp
                        )
                )
            }
        }

        // =========================================
        // LAZY LOG TIMELINE
        // =========================================

        if (filteredLogs.isEmpty()) {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 35.dp),

                contentAlignment = Alignment.Center
            ) {

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Text(
                        text = "â—·",
                        color = Color(0xFF9295A9),
                        fontSize = 30.sp
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "No fetch activity recorded yet.",
                        color = Color(0xFF9295A9),
                        fontSize = 13.sp
                    )
                }
            }

        } else {

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp),

                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {

                itemsIndexed(
                    items = filteredLogs,

                    key = { _, log ->
                        log.id
                    }
                ) { index, log ->

                    FetchLogItem(
                        log = log,
                        isFirst = index == 0,
                        isLast = index == filteredLogs.lastIndex
                    )
                }
            }
        }
    }

    // =============================================
    // CLEAR ALL CONFIRMATION DIALOG
    // =============================================

    if (showClearConfirmation) {

        AlertDialog(

            onDismissRequest = {
                showClearConfirmation = false
            },

            containerColor = Color(0xFF171B37),

            title = {
                Text(
                    text = "Clear all logs?",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            },

            text = {
                Text(
                    text = "This will permanently delete all stored fetch logs. This action cannot be undone.",
                    color = Color(0xFFB8B8D2)
                )
            },

            confirmButton = {

                TextButton(
                    onClick = {
                        showClearConfirmation = false
                        onClearAll()
                    }
                ) {

                    Text(
                        text = "Clear All",
                        color = Color(0xFFFF647C)
                    )
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        showClearConfirmation = false
                    }
                ) {

                    Text(
                        text = "Cancel",
                        color = Color.White
                    )
                }
            }
        )
    }
}

