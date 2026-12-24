
package com.mohan.sashq.ui.theme

import androidx.compose.ui.graphics.Color

data class SasHQPalette(
    val background: Color,
    val backgroundGlow: Color,
    val surface: Color,
    val surfaceHighlight: Color,
    val primary: Color,
    val primaryGlow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val active: Color
)

object SasHQColors {

    val Dark = SasHQPalette(
        background = Color(0xFF080B20),
        backgroundGlow = Color(0xFF24104A),
        surface = Color(0xFF111630),
        surfaceHighlight = Color(0xFF1B2050),
        primary = Color(0xFF7657FF),
        primaryGlow = Color(0xFF9B7AFF),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFB8B9D5),
        border = Color(0xFF7050DB),
        active = Color(0xFF35D39A)
    )

    val Light = SasHQPalette(
        background = Color(0xFFF3F2FC),
        backgroundGlow = Color(0xFFE2D9FF),
        surface = Color(0xFFFFFFFF),
        surfaceHighlight = Color(0xFFEDE9FF),
        primary = Color(0xFF6545D8),
        primaryGlow = Color(0xFF9278EF),
        textPrimary = Color(0xFF17152A),
        textSecondary = Color(0xFF68647C),
        border = Color(0xFFB9A8F5),
        active = Color(0xFF168B61)
    )
}

