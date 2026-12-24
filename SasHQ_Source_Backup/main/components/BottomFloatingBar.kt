
package com.mohan.sashq.main.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mohan.sashq.ui.theme.SasHQPalette

@Composable
fun BottomFloatingBar(
    colors: SasHQPalette,
    selectedPage: String,
    onPageSelected: (String) -> Unit
) {

    val pages = listOf(
        Triple("Home", "âŒ‚", "Home"),
        Triple("Updates", "â™§", "Updates"),
        Triple("Fetch", "â–¤", "Fetch Details")
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                12.dp,
                RoundedCornerShape(26.dp),
                ambientColor = colors.primary,
                spotColor = colors.primaryGlow
            )
            .clip(RoundedCornerShape(26.dp))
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
                RoundedCornerShape(26.dp)
            )
            .padding(horizontal = 8.dp, vertical = 9.dp),

        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {

        pages.forEach { (page, icon, label) ->

            val selected = selectedPage == page

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        onPageSelected(page)
                    }
                    .background(
                        if (selected)
                            colors.primary.copy(alpha = 0.18f)
                        else
                            Color.Transparent
                    )
                    .padding(vertical = 5.dp),

                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text(
                    text = icon,
                    fontSize = 23.sp,
                    color = if (selected)
                        colors.primaryGlow
                    else
                        colors.textSecondary
                )

                Text(
                    text = label,
                    fontSize = 10.sp,
                    fontWeight = if (selected)
                        FontWeight.Bold
                    else
                        FontWeight.Normal,
                    color = if (selected)
                        colors.textPrimary
                    else
                        colors.textSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

