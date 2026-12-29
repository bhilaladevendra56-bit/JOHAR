package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ArenaDarkColorScheme = darkColorScheme(
    primary = FlamePrimary,
    onPrimary = Color.White,
    primaryContainer = FlameContainer,
    onPrimaryContainer = OnFlameContainer,
    secondary = CyberGold,
    onSecondary = Color(0xFF1F1600),
    secondaryContainer = CyberGoldContainer,
    onSecondaryContainer = OnCyberGoldContainer,
    tertiary = TacticalEmerald,
    onTertiary = Color(0xFF002116),
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = ArenaObsidian,
    onBackground = TextPrimary,
    surface = ArenaSurfaceLow,
    onSurface = TextPrimary,
    surfaceVariant = ArenaSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ArenaObsidian,
    surfaceContainerLow = ArenaSurfaceLow,
    surfaceContainer = ArenaSurface,
    surfaceContainerHigh = ArenaSurfaceHigh,
    surfaceContainerHighest = ArenaSurfaceHighest,
    outline = ArenaOutline,
    outlineVariant = ArenaOutlineSubtle,
    error = DangerCrimson,
    onError = Color.White,
    errorContainer = DangerContainer,
    onErrorContainer = Color(0xFFFECACA)
)

private val ArenaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BooyahArenaTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = ArenaDarkColorScheme,
        typography = AppTypography,
        shapes = ArenaShapes,
        content = content
    )
}
