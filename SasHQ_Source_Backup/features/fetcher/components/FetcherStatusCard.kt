
package com.mohan.sashq.features.fetcher.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mohan.sashq.features.fetcher.models.FetcherStatus
import com.mohan.sashq.main.components.EngineToggle

@Composable
fun FetcherStatusCard(
    engineEnabled: Boolean,
    status: FetcherStatus?,
    nextFetchTime: String?,
    onEngineToggle: () -> Unit,
    countdown: String? = null
) {

    val effectiveStatus = when {
        !engineEnabled -> FetcherStatus.DISABLED
        status == null -> FetcherStatus.ACTIVE
        else -> status
    }

    val accent = when (effectiveStatus) {
        FetcherStatus.ACTIVE -> Color(0xFF20D9A1)
        FetcherStatus.SLEEP_MODE -> Color(0xFFBD79FF)
        FetcherStatus.DISABLED -> Color(0xFF9295A9)
        FetcherStatus.FAILED -> Color(0xFFFF647C)
    }

    val statusText = when (effectiveStatus) {
        FetcherStatus.ACTIVE -> "Active"
        FetcherStatus.SLEEP_MODE -> "Sleep Mode"
        FetcherStatus.DISABLED -> "Disabled"
        FetcherStatus.FAILED -> "Failed"
    }

    val description = when (effectiveStatus) {
        FetcherStatus.ACTIVE -> "Monitoring for updates"
        FetcherStatus.SLEEP_MODE -> "Outside working hours"
        FetcherStatus.DISABLED -> "Fetcher disabled by admin"
        FetcherStatus.FAILED -> "Monitoring interrupted"
    }

    val nextFetch = if (
        !engineEnabled ||
        effectiveStatus != FetcherStatus.ACTIVE
    ) {
        "Not scheduled"
    } else {
        nextFetchTime ?: "Calculating..."
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF11152D))
            .border(
                1.dp,
                accent.copy(alpha = 0.55f),
                RoundedCornerShape(20.dp)
            )
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        // SINE WAVE ICON
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "∿",
                color = accent,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.width(10.dp))

        // ENGINE TOGGLE — NOW BESIDE THE SINE WAVE
        EngineToggle(
            enabled = engineEnabled,
            onToggle = onEngineToggle,
            modifier = Modifier,
            compact = true
        )

        Spacer(Modifier.width(14.dp))

        // FETCHER STATUS — NO TOGGLE INSIDE THIS COLUMN
        Column(
            modifier = Modifier.weight(1f)
        ) {

            Text(
                text = "Fetcher Status",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(5.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(accent)
                )

                Spacer(Modifier.width(7.dp))

                Text(
                    text = statusText,
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = description,
                color = Color(0xFFB8B8D2),
                fontSize = 10.sp
            )
        }

        // DIVIDER
        Spacer(Modifier.width(12.dp))

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(48.dp)
                .background(Color(0xFF514477))
        )

        Spacer(Modifier.width(12.dp))

        // NEXT FETCH
        Column(
            modifier = Modifier.weight(0.85f)
        ) {

            Text(
                text = "Next Fetch",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = nextFetch,
                color = accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            if (
                engineEnabled &&
                effectiveStatus == FetcherStatus.ACTIVE &&
                countdown != null
            ) {
                Text(
                    text = "in $countdown",
                    color = Color.White,
                    fontSize = 10.sp
                )
            }
        }
    }
}
