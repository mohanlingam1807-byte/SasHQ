
package com.mohan.sashq.main.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme

import com.mohan.sashq.main.components.TopFloatingBar
import com.mohan.sashq.main.components.BottomFloatingBar
import com.mohan.sashq.ui.theme.SasHQColors

@Composable
fun MainLayout(
    engineEnabled: Boolean,
    selectedPage: String,
    onEngineToggle: () -> Unit,
    onSettingsClick: () -> Unit,
    onPageSelected: (String) -> Unit,
    onLoginClick: () -> Unit = {},
    content: @Composable (
        engineEnabled: Boolean,
        onEngineToggle: () -> Unit
    ) -> Unit
) {

    val colors = SasHQColors.Dark

    MaterialTheme {

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .drawBehind {

                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(
                                colors.backgroundGlow.copy(alpha = 0.55f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, 0f),
                            radius = size.width * 1.1f
                        )
                    )

                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(
                                colors.primary.copy(alpha = 0.10f),
                                Color.Transparent
                            ),
                            center = Offset(size.width, size.height),
                            radius = size.width * 0.9f
                        )
                    )
                }

        ) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(
                        horizontal = 14.dp,
                        vertical = 10.dp
                    ),
                verticalArrangement = Arrangement.SpaceBetween
            ) {

                // TOP BAR - ENGINE TOGGLE REMOVED

                TopFloatingBar(
                    colors = colors,
                    onSettingsClick = onSettingsClick,
                    onLoginClick = onLoginClick
                )

                // CURRENT PAGE CONTENT

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {

                    content(
                        engineEnabled,
                        onEngineToggle
                    )
                }

                // BOTTOM NAVIGATION

                BottomFloatingBar(
                    colors = colors,
                    selectedPage = selectedPage,
                    onPageSelected = onPageSelected
                )
            }
        }
    }
}
