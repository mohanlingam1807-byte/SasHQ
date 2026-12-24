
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mohan.sashq.features.fetcher.models.FetchEventType
import com.mohan.sashq.features.fetcher.models.FetchLog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun FetchLogItem(
    log: FetchLog,
    isFirst: Boolean = false,
    isLast: Boolean = false
) {

    val accent = when (log.eventType) {

        FetchEventType.UPDATED,
        FetchEventType.SUCCESS,
        FetchEventType.ENGINE_ON,
        FetchEventType.MONITORING_RESUMED ->
            Color(0xFF20D9A1)

        FetchEventType.FAILED ->
            Color(0xFFFF647C)

        FetchEventType.SLEEP_MODE ->
            Color(0xFFBD79FF)

        FetchEventType.ENGINE_OFF ->
            Color(0xFF9295A9)
    }

    val label = when (log.eventType) {

        FetchEventType.UPDATED -> "Updated"
        FetchEventType.SUCCESS -> "Success"
        FetchEventType.FAILED -> "Failed"
        FetchEventType.SLEEP_MODE -> "Not Working Hour"
        FetchEventType.ENGINE_OFF -> "Engine Off"
        FetchEventType.ENGINE_ON -> "Engine On"
        FetchEventType.MONITORING_RESUMED -> "Active"
    }

    val symbol = when (log.eventType) {

        FetchEventType.UPDATED -> "âš‘"
        FetchEventType.SUCCESS -> "âœ“"
        FetchEventType.FAILED -> "!"
        FetchEventType.SLEEP_MODE -> "â—·"
        FetchEventType.ENGINE_OFF -> "â…¡"
        FetchEventType.ENGINE_ON -> "â–¶"
        FetchEventType.MONITORING_RESUMED -> "âœ“"
    }

    val formatter = SimpleDateFormat(
        "dd MMM yyyy, hh:mm a 'IST'",
        Locale.ENGLISH
    ).apply {
        timeZone = TimeZone.getTimeZone("Asia/Kolkata")
    }

    val timestamp = formatter.format(Date(log.timestamp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 82.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        // TIMELINE RAIL

        Box(
            modifier = Modifier
                .width(25.dp)
                .height(82.dp)
                .drawBehind {

                    val centerX = size.width / 2f

                    if (!isFirst) {
                        drawLine(
                            color = accent.copy(alpha = 0.55f),
                            start = Offset(centerX, 0f),
                            end = Offset(centerX, size.height / 2f),
                            strokeWidth = 2.dp.toPx()
                        )
                    }

                    if (!isLast) {
                        drawLine(
                            color = accent.copy(alpha = 0.55f),
                            start = Offset(centerX, size.height / 2f),
                            end = Offset(centerX, size.height),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {

            Box(
                modifier = Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .border(
                        2.dp,
                        Color(0xFF11152D),
                        CircleShape
                    )
            )
        }

        Spacer(Modifier.width(5.dp))

        // LOG CARD

        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(17.dp))
                .background(Color(0xFF0C1026))
                .border(
                    1.dp,
                    accent.copy(alpha = 0.17f),
                    RoundedCornerShape(17.dp)
                )
                .padding(
                    horizontal = 11.dp,
                    vertical = 12.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {

            // EVENT ICON

            Box(
                modifier = Modifier
                    .size(49.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.13f))
                    .border(
                        1.dp,
                        accent.copy(alpha = 0.25f),
                        RoundedCornerShape(13.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {

                Text(
                    text = symbol,
                    color = accent,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(11.dp))

            // EVENT INFORMATION

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {

                Text(
                    text = timestamp,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(5.dp))

                Text(
                    text = log.message,
                    color = Color(0xFFB8B8D2),
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }

            Spacer(Modifier.width(7.dp))

            // STATUS BADGE

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(accent.copy(alpha = 0.12f))
                    .border(
                        1.dp,
                        accent.copy(alpha = 0.65f),
                        RoundedCornerShape(22.dp)
                    )
                    .padding(
                        horizontal = 9.dp,
                        vertical = 7.dp
                    ),
                contentAlignment = Alignment.Center
            ) {

                Text(
                    text = label,
                    color = accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

