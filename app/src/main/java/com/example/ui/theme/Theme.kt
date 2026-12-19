package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GamferDarkColorScheme = darkColorScheme(
    primary = DarkRoseCoral,
    onPrimary = DarkOnRoseCoral,
    primaryContainer = DarkRoseContainer,
    onPrimaryContainer = DarkOnRoseContainer,
    secondary = DarkChampagne,
    onSecondary = DarkOnChampagne,
    secondaryContainer = DarkChampagneContainer,
    onSecondaryContainer = DarkOnChampagneContainer,
    tertiary = DarkPlum,
    onTertiary = DarkOnPlum,
    tertiaryContainer = DarkPlumContainer,
    onTertiaryContainer = DarkOnPlumContainer,
    background = MidnightVelvetBackground,
    onBackground = WarmCreamText,
    surface = MidnightVelvetSurface,
    onSurface = WarmCreamText,
    surfaceVariant = MidnightSurfaceVariant,
    onSurfaceVariant = MutedCreamText,
    outline = DarkRoseOutline,
    outlineVariant = DarkRoseOutlineVariant
)

private val GamferLightColorScheme = lightColorScheme(
    primary = RoseCrimson,
    onPrimary = OnRoseCrimson,
    primaryContainer = RoseBlushContainer,
    onPrimaryContainer = OnRoseBlushContainer,
    secondary = WarmGold,
    onSecondary = OnWarmGold,
    secondaryContainer = ChampagneContainer,
    onSecondaryContainer = OnChampagneContainer,
    tertiary = PlumAccent,
    onTertiary = OnPlumAccent,
    tertiaryContainer = PlumContainer,
    onTertiaryContainer = OnPlumContainer,
    background = WarmIvoryBackground,
    onBackground = DeepWineText,
    surface = WarmIvorySurface,
    onSurface = DeepWineText,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = MutedWineText,
    outline = SoftRoseOutline,
    outlineVariant = SoftRoseOutlineVariant
)

val GamferShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun GamferTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) GamferDarkColorScheme else GamferLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = GamferShapes,
        content = content
    )
}
