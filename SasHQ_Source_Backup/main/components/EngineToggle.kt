
package com.mohan.sashq.main.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EngineToggle(
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {

    val trackColor by animateColorAsState(
        if (enabled) Color(0xFF20C982)
        else Color(0xFF626574),
        tween(250),
        label = "TrackColor"
    )

    val iconColor by animateColorAsState(
        if (enabled) Color(0xFF9B83FF)
        else Color(0xFF777888),
        tween(250),
        label = "IconColor"
    )

    val knobPosition by animateDpAsState(
        if (enabled) 13.dp else 2.dp,
        tween(250),
        label = "KnobPosition"
    )

    Row(
        modifier = modifier
            .width(72.dp)
            .height(38.dp)
            .clip(CircleShape)
            .background(Color(0xFF09091F))
            .border(1.dp, Color(0xFF39305F), CircleShape)
            .clickable { onToggle() }
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {

        Text(
            text = "â—‰",
            color = iconColor,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )

        Box(
            modifier = Modifier
                .width(34.dp)
                .height(23.dp)
                .clip(CircleShape)
                .background(trackColor),
            contentAlignment = Alignment.CenterStart
        ) {

            Box(
                modifier = Modifier
                    .offset(x = knobPosition)
                    .size(19.dp)
                    .background(Color.White, CircleShape)
            )
        }
    }
}

