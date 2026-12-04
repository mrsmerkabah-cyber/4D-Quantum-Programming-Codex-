package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.PI

// Abyssal Quantum Dark Palette
val AbyssalVoid = Color(0xFF04070A)
val AbyssalDeep = Color(0xFF070D12)
val AbyssalPanel = Color(0xFF0B151B)
val AbyssalPanelElevated = Color(0xFF0E1B22)
val AbyssalWell = Color(0xFF03090C)
val AbyssalCanvasTop = Color(0xFF03171B)
val AbyssalCanvasBottom = Color(0xFF01070A)

val QuantumCyan = Color(0xFF3EF0E2)
val QuantumCyanBright = Color(0xFFEAFFFB)
val QuantumGreen = Color(0xFF55E39A)
val PureAmber = Color(0xFFF5C542)
val AlertRose = Color(0xFFFF6F8F)

val CodexText = Color(0xFFD9F5F3)
val CodexTextMuted = Color(0xFFB6D8D6)
val CodexDim = Color(0xFF7EA6AB)

val LineSubtle = Color(0x293EF0E2)
val LineStrong = Color(0x613EF0E2)
val CyanTint = Color(0x143EF0E2)
val CyanTintStrong = Color(0x333EF0E2)
val GreenTint = Color(0x1A55E39A)
val GreenBorder = Color(0x7355E39A)
val AmberTint = Color(0x24F5C542)
val AmberBorder = Color(0x66F5C542)
val RoseTint = Color(0x1FFF6F8F)
val RoseBorder = Color(0x80FF6F8F)

val OnQuantumCyan = Color(0xFF032024)

/**
 * Maps quantum phase φ ∈ [0, π] to hue:
 * φ = 0 (dash-only, w = +1) -> 190° (cyan/teal)
 * φ = π (dot-only, w = -1) -> 30° (amber/magenta-red range per reference)
 */
fun phaseHue(phi: Double): Float {
    val hue = 190.0 - 160.0 * (phi / PI)
    return hue.toFloat().coerceIn(0f, 360f)
}

fun phaseColor(phi: Double, alpha: Float = 1f): Color {
    return Color.hsl(
        hue = phaseHue(phi),
        saturation = 0.92f,
        lightness = 0.62f,
        alpha = alpha.coerceIn(0f, 1f),
    )
}
