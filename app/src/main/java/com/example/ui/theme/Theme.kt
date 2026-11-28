package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GrandLineDarkColorScheme = darkColorScheme(
    primary = BountyGold,
    onPrimary = GrandNavy,
    primaryContainer = Color(0xFF3E3012),
    onPrimaryContainer = BrightGold,
    secondary = SeaTeal,
    onSecondary = CloudWhite,
    secondaryContainer = SlateSea,
    onSecondaryContainer = MutedMist,
    tertiary = PirateCrimson,
    onTertiary = CloudWhite,
    tertiaryContainer = CrimsonDark,
    onTertiaryContainer = Color(0xFFFFDAD6),
    background = GrandNavy,
    onBackground = CloudWhite,
    surface = DeepOcean,
    onSurface = CloudWhite,
    surfaceVariant = SlateSea,
    onSurfaceVariant = MutedMist,
    outline = Color(0xFF3A5275),
    error = Color(0xFFFF6B6B),
    onError = GrandNavy
)

private val GrandLineLightColorScheme = lightColorScheme(
    primary = CrimsonDark,
    onPrimary = CloudWhite,
    primaryContainer = ParchmentWarm,
    onPrimaryContainer = InkSepia,
    secondary = DeepOcean,
    onSecondary = CloudWhite,
    secondaryContainer = Color(0xFFD6E4F0),
    onSecondaryContainer = GrandNavy,
    tertiary = BountyGold,
    onTertiary = InkSepia,
    background = Color(0xFFFAF3E3),
    onBackground = InkSepia,
    surface = ParchmentCream,
    onSurface = InkSepia,
    surfaceVariant = ParchmentWarm,
    onSurfaceVariant = MutedInk,
    outline = ParchmentBorder,
    error = PirateCrimson,
    onError = CloudWhite
)

private val GrandLineShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun GrandLineTheme(
    darkTheme: Boolean = true, // Maritime dark navy + parchment cards fits One Piece RPG aesthetics best
    content: @Composable () -> Unit
) {
    val scheme = if (darkTheme || isSystemInDarkTheme()) {
        GrandLineDarkColorScheme
    } else {
        GrandLineLightColorScheme
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = GrandLineTypography,
        shapes = GrandLineShapes,
        content = content
    )
}
