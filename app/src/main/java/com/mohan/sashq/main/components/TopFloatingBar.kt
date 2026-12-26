package com.mohan.sashq.main.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

import com.mohan.sashq.R
import com.mohan.sashq.features.dashboard.DashboardViewModel
import com.mohan.sashq.ui.theme.SasHQPalette

@Composable
fun TopFloatingBar(
    colors: SasHQPalette,
    onSettingsClick: () -> Unit,
    onLoginClick: () -> Unit
) {

    val screenWidth = LocalConfiguration.current.screenWidthDp
    val compact = screenWidth < 360

    val logoSize = if (compact) 36.dp else 44.dp
    val notificationSize = if (compact) 38.dp else 44.dp

    val horizontalPadding = if (compact) 6.dp else 10.dp
    val itemSpacing = if (compact) 4.dp else 8.dp

    val titleSize = if (compact) 16.sp else 19.sp

    // Dashboard ViewModel
    val dashboardViewModel: DashboardViewModel = viewModel()
    val dashboardState by dashboardViewModel.state.collectAsState()

    // Locally stored student data
    val student = dashboardState.student

    // Greeting depends on saved student data,
    // NOT the current SASTRA authentication session.
    val greeting = if (student != null) {
        "Hello, ${student.name}!"
    } else {
        "DEMO MODE."
    }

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
                1.dp,
                colors.border,
                RoundedCornerShape(28.dp)
            )
            .padding(
                horizontal = horizontalPadding,
                vertical = 9.dp
            ),

        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(itemSpacing)
    ) {

        // SasHQ Logo
        Image(
            painter = painterResource(R.drawable.sashq_logo),
            contentDescription = "SasHQ Logo",
            modifier = Modifier
                .size(logoSize)
                .clip(RoundedCornerShape(11.dp))
                .background(colors.surface)
                .border(
                    1.dp,
                    colors.border,
                    RoundedCornerShape(11.dp)
                ),
            contentScale = ContentScale.Crop
        )

        // SasHQ Branding and Greeting
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy((-2).dp)
        ) {

            Text(
                text = "SasHQ",
                modifier = Modifier.offset(y = 2.dp),
                fontSize = titleSize,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = greeting,
                fontSize = if (compact) 11.sp else 13.sp,
                fontWeight = FontWeight.Normal,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // SASTRA Login Button
        Image(
            painter = painterResource(
                R.drawable.neon_user_login_button
            ),
            contentDescription = "SASTRA Login",
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(colors.surface)
                .border(
                    1.dp,
                    colors.border,
                    CircleShape
                )
                .clickable {
                    onLoginClick()
                },
            contentScale = ContentScale.Crop
        )
// Notification Center
        NotificationCenterButton(
            colors = colors,
            onClick = onSettingsClick,
            buttonSize = notificationSize
        )
    }
}

