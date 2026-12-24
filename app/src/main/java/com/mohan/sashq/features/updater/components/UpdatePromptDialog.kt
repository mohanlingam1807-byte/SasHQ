package com.mohan.sashq.features.updater.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.mohan.sashq.domain.updater.UpdateInfo
import com.mohan.sashq.ui.theme.SasHQPalette

@Composable
fun UpdatePromptDialog(
    updateInfo: UpdateInfo,
    colors: SasHQPalette,
    isDownloading: Boolean = false,
    isDownloaded: Boolean = false,
    isInstalling: Boolean = false,
    downloadProgress: Int = 0,
    onUpdate: () -> Unit,
    onLater: () -> Unit
) {

    val busy = isDownloading || isInstalling

    val buttonText = when {
        isDownloading -> "DOWNLOADING..."
        isInstalling -> "OPENING INSTALLER..."
        isDownloaded -> "INSTALL UPDATE"
        else -> "UPDATE NOW"
    }

    AlertDialog(
        onDismissRequest = {
            if (!busy) {
                onLater()
            }
        },

        containerColor = colors.surface,
        shape = RoundedCornerShape(24.dp),

        title = {

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Text(
                    text = "SasHQ Update",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )

                Text(
                    text = "A new version is available!",
                    fontSize = 13.sp,
                    color = colors.active
                )
            }
        },

        text = {

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                // VERSION CARD

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            colors.surfaceHighlight,
                            RoundedCornerShape(14.dp)
                        )
                        .padding(14.dp)
                ) {

                    Text(
                        text = "LATEST VERSION",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textSecondary
                    )

                    Text(
                        text = "SasHQ v${updateInfo.versionName}",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }

                // RELEASE NOTES

                Text(
                    text = "What's new",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )

                Text(
                    text = updateInfo.releaseNotes,
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )

                // DOWNLOAD PROGRESS

                if (isDownloading) {

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        LinearProgressIndicator(
                            progress = {
                                downloadProgress.coerceIn(0, 100) / 100f
                            },
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.primary,
                            trackColor = colors.surfaceHighlight
                        )

                        Text(
                            text = "Downloading... $downloadProgress%",
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                    }
                }

                // DOWNLOAD COMPLETE

                if (isDownloaded) {

                    Text(
                        text = "Download complete. APK signature verified.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.active
                    )
                }

                // INSTALLATION IN PROGRESS

                if (isInstalling) {

                    Text(
                        text = "Waiting for Android installer...",
                        fontSize = 12.sp,
                        color = colors.textSecondary
                    )
                }
            }
        },

        confirmButton = {

            Button(
                onClick = onUpdate,
                enabled = !busy,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary
                )
            ) {

                Text(
                    text = buttonText,
                    fontWeight = FontWeight.Bold
                )
            }
        },

        dismissButton = {

            TextButton(
                onClick = onLater,
                enabled = !busy
            ) {

                Text(
                    text = "LATER",
                    color = colors.textSecondary
                )
            }
        }
    )
}