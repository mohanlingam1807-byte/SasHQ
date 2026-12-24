package com.mohan.sashq.features.updater.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.mohan.sashq.domain.updater.UpdateInfo
import com.mohan.sashq.features.updater.models.UpdateUiState
import com.mohan.sashq.ui.theme.SasHQPalette

@Composable
fun AppUpdateScreen(
    colors: SasHQPalette,
    currentVersion: String,
    updateState: UpdateUiState,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (UpdateInfo) -> Unit,
    onInstallUpdate: () -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {

        Text(
            text = "SasHQ Updater",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )

        Text(
            text = "Application version and updates",
            fontSize = 12.sp,
            color = colors.textSecondary
        )

        // CURRENT VERSION CARD

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    colors.surface,
                    RoundedCornerShape(18.dp)
                )
                .border(
                    1.dp,
                    colors.border.copy(alpha = 0.45f),
                    RoundedCornerShape(18.dp)
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Text(
                text = "INSTALLED VERSION",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textSecondary
            )

            Text(
                text = "SasHQ v$currentVersion",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            Text(
                text = "Your current application version",
                fontSize = 12.sp,
                color = colors.textSecondary
            )
        }

        // UPDATE STATUS CARD

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    colors.surface,
                    RoundedCornerShape(18.dp)
                )
                .border(
                    1.dp,
                    colors.border.copy(alpha = 0.45f),
                    RoundedCornerShape(18.dp)
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                text = "UPDATE STATUS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textSecondary
            )

            when (val state = updateState) {

                UpdateUiState.Idle -> {

                    Text(
                        text = "Check for updates",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )

                    Text(
                        text = "Check GitHub for the latest SasHQ release.",
                        fontSize = 13.sp,
                        color = colors.textSecondary
                    )

                    ActionButton(
                        text = "Check for updates",
                        colors = colors,
                        onClick = onCheckForUpdates
                    )
                }

                UpdateUiState.Checking -> {

                    CircularProgressIndicator(
                        modifier = Modifier.size(30.dp),
                        color = colors.primary
                    )

                    Text(
                        text = "Checking for updates...",
                        color = colors.textPrimary
                    )
                }

                UpdateUiState.UpToDate -> {

                    Text(
                        text = "You're up to date!",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.active
                    )

                    Text(
                        text = "You are using the latest available version.",
                        fontSize = 13.sp,
                        color = colors.textSecondary
                    )

                    ActionButton(
                        text = "Check again",
                        colors = colors,
                        onClick = onCheckForUpdates
                    )
                }

                is UpdateUiState.Available -> {

                    Text(
                        text = "New version available!",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.active
                    )

                    Text(
                        text = "SasHQ v${state.updateInfo.versionName}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )

                    Text(
                        text = "Release notes",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textSecondary
                    )

                    Text(
                        text = state.updateInfo.releaseNotes,
                        fontSize = 13.sp,
                        color = colors.textPrimary
                    )

                    ActionButton(
                        text = "Download update",
                        colors = colors,
                        onClick = {
                            onDownloadUpdate(state.updateInfo)
                        }
                    )
                }

                is UpdateUiState.Downloading -> {

                    Text(
                        text = "Downloading update...",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )

                    LinearProgressIndicator(
                        progress = {
                            state.progress.coerceIn(0, 100) / 100f
                        },
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.primary,
                        trackColor = colors.surfaceHighlight
                    )

                    Text(
                        text = "${state.progress}% completed",
                        color = colors.textSecondary,
                        fontSize = 13.sp
                    )
                }

                is UpdateUiState.Downloaded -> {

                    Text(
                        text = "Download complete!",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.active
                    )

                    Text(
                        text = "The APK has been downloaded and verified.",
                        fontSize = 13.sp,
                        color = colors.textSecondary
                    )

                    ActionButton(
                        text = "Install update",
                        colors = colors,
                        onClick = onInstallUpdate
                    )
                }

                UpdateUiState.Installing -> {

                    CircularProgressIndicator(
                        modifier = Modifier.size(30.dp),
                        color = colors.primary
                    )

                    Text(
                        text = "Opening Android installer...",
                        color = colors.textPrimary
                    )
                }

                is UpdateUiState.Error -> {

                    Text(
                        text = "Update failed",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFF7070)
                    )

                    Text(
                        text = state.message,
                        fontSize = 13.sp,
                        color = colors.textSecondary
                    )

                    ActionButton(
                        text = "Try again",
                        colors = colors,
                        onClick = onCheckForUpdates
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ActionButton(
    text: String,
    colors: SasHQPalette,
    onClick: () -> Unit
) {

    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = Color.White
        )
    ) {

        Text(
            text = text,
            fontWeight = FontWeight.SemiBold
        )
    }
}