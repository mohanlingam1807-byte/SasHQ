
package com.mohan.sashq.main.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mohan.sashq.R
import com.mohan.sashq.ui.theme.SasHQPalette

@Composable
fun TopFloatingBar(
    colors: SasHQPalette,
    engineEnabled: Boolean,
    onEngineToggle: () -> Unit,
    onSettingsClick: () -> Unit
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = colors.primary,
                spotColor = colors.primaryGlow
            )
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        colors.surfaceHighlight,
                        colors.surface
                    )
                )
            )
            .border(
                width = 1.dp,
                color = colors.border,
                shape = RoundedCornerShape(28.dp)
            )
            .padding(
                horizontal = 10.dp,
                vertical = 12.dp
            ),

        verticalAlignment = Alignment.CenterVertically
    ) {

        // SasHQ Logo
        Image(
            painter = painterResource(R.drawable.sashq_logo),
            contentDescription = "SasHQ Logo",
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface)
                .border(
                    1.dp,
                    colors.border,
                    RoundedCornerShape(14.dp)
                ),
            contentScale = ContentScale.Crop
        )

        Spacer(modifier = Modifier.width(9.dp))

        // Branding
        Column(
            modifier = Modifier.weight(1f)
        ) {

            Text(
                text = "SasHQ",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1
            )

            Text(
                text = "SASTRA HEADQUARTERS",
                fontSize = 8.sp,
                letterSpacing = 1.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textSecondary,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Independent animated engine control
        EngineToggle(
            enabled = engineEnabled,
            onToggle = onEngineToggle
        )

        Spacer(modifier = Modifier.width(9.dp))

        // Notification Center
        NotificationCenterButton(
            colors = colors,
            onClick = onSettingsClick
        )
    }
}

