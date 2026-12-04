package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MetatronDarkColorScheme = darkColorScheme(
    primary = QuantumCyan,
    onPrimary = OnQuantumCyan,
    primaryContainer = CyanTintStrong,
    onPrimaryContainer = QuantumCyanBright,
    secondary = QuantumGreen,
    onSecondary = OnQuantumCyan,
    secondaryContainer = GreenTint,
    onSecondaryContainer = QuantumGreen,
    tertiary = PureAmber,
    onTertiary = OnQuantumCyan,
    tertiaryContainer = AmberTint,
    onTertiaryContainer = PureAmber,
    error = AlertRose,
    onError = AbyssalVoid,
    errorContainer = RoseTint,
    onErrorContainer = AlertRose,
    background = AbyssalVoid,
    onBackground = CodexText,
    surface = AbyssalDeep,
    onSurface = CodexText,
    surfaceVariant = AbyssalPanel,
    onSurfaceVariant = CodexDim,
    surfaceContainerLowest = AbyssalWell,
    surfaceContainerLow = AbyssalDeep,
    surfaceContainer = AbyssalPanel,
    surfaceContainerHigh = AbyssalPanelElevated,
    outline = LineStrong,
    outlineVariant = LineSubtle,
)

val MetatronShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

@Composable
fun MetatronHypercubeTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = MetatronDarkColorScheme,
        typography = MetatronTypography,
        shapes = MetatronShapes,
        content = content,
    )
}
