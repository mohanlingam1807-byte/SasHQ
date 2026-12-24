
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
import com.mohan.sashq.features.fetcher.models.MonitoringSchedule

@Composable
fun MonitoringScheduleCard(
    schedule: MonitoringSchedule
) {

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF11152D))
            .border(
                1.dp,
                Color(0xFF6545B5),
                RoundedCornerShape(20.dp)
            )
            .padding(16.dp)
    ) {

        Text(
            "Monitoring Schedule",
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Fetcher operating hours",
            color = Color(0xFFB8B8D2),
            fontSize = 11.sp
        )

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            ScheduleItem(
                title = "Working Hours",
                time = "${schedule.workingStart} â€“ ${schedule.workingEnd}",
                accent = Color(0xFF20D9A1),
                modifier = Modifier.weight(1f)
            )

            Box(
                Modifier
                    .width(1.dp)
                    .height(45.dp)
                    .background(Color(0xFF514477))
            )

            ScheduleItem(
                title = "Sleep Mode",
                time = "${schedule.sleepStart} â€“ ${schedule.sleepEnd}",
                accent = Color(0xFFBD79FF),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ScheduleItem(
    title: String,
    time: String,
    accent: Color,
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier.padding(horizontal = 6.dp)
    ) {

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {

            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent)
            )

            Spacer(Modifier.width(6.dp))

            Text(
                title,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(Modifier.height(7.dp))

        Text(
            time,
            color = accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

