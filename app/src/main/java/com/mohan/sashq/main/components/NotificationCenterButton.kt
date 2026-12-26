
package com.mohan.sashq.main.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mohan.sashq.R
import com.mohan.sashq.ui.theme.SasHQPalette

@Composable
fun NotificationCenterButton(
    colors: SasHQPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 46.dp
) {

    val shape = RoundedCornerShape(12.dp)

    val interactionSource = remember {
        MutableInteractionSource()
    }

    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = tween(120),
        label = "Notification button animation"
    )

    Box(
        modifier = modifier
            .size(buttonSize)
            .scale(scale)
            .clip(shape)
            .background(colors.surface)
            .border(
                width = 1.dp,
                color = colors.border,
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .semantics {
                contentDescription = "Open Notification Settings"
            },
        contentAlignment = Alignment.Center
    ) {

        Image(
            painter = painterResource(
                R.drawable.notification_center_icon
            ),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(buttonSize * 1.08f)
        )
    }
}
