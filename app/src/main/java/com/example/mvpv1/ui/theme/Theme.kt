package com.example.mvpv1.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val ScamGuardColorScheme = lightColorScheme(
    primary = ProtectionGreen,
    onPrimary = BubbleCream,
    secondary = WoodPost,
    onSecondary = BubbleCream,
    tertiary = WarningAmber,
    onTertiary = BubbleCream,
    error = WarningTerracotta,
    onError = BubbleCream,
    background = SkyProtectedBottom,
    onBackground = BubbleInkTitle,
    surface = BubbleCream,
    onSurface = BubbleInkTitle,
    surfaceVariant = StoneTop,
    onSurfaceVariant = StoneSubInk,
    outline = WoodOutline
)

/** Always uses the calm storybook palette (dynamic wallpaper colors disabled by design). */
@Composable
fun MvpV1Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ScamGuardColorScheme,
        typography = Typography,
        content = content
    )
}
