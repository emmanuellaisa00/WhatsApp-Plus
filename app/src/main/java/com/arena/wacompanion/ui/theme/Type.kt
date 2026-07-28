package com.arena.wacompanion.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily

val CompanionTypography = Typography().run {
    copy(
        displaySmall = displaySmall.copy(fontFamily = FontFamily.SansSerif),
        headlineMedium = headlineMedium.copy(fontFamily = FontFamily.SansSerif),
        titleLarge = titleLarge.copy(fontFamily = FontFamily.SansSerif),
        bodyLarge = bodyLarge.copy(fontFamily = FontFamily.SansSerif)
    )
}
