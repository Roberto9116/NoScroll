package com.noscroll.app.ui.theme

import androidx.compose.ui.graphics.Color

data class NoScrollColors(
    val background: Color,
    val foreground: Color,
    val card: Color,
    val muted: Color,
    val mutedForeground: Color,
    val border: Color,
    val ring: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val info: Color,
    val switchOn: Color,
    val switchOff: Color,
    val switchThumbOn: Color,
    val switchThumbOff: Color,
    val pressOverlay: Color,
    val pressOpacity: Float,
    val pressOverlayInverse: Color,
    val pressOpacityInverse: Float,
    val isDark: Boolean
)

val LightNoScrollColors = NoScrollColors(
    background = Color(0xFFFFFFFF),
    foreground = Color(0xFF09090B),
    card = Color(0xFFF0F0F3),
    muted = Color(0xFFF4F4F5),
    mutedForeground = Color(0xFF71717A),
    border = Color(0xFFE4E4E7),
    ring = Color(0xFF09090B),
    success = Color(0xFF22C55E),
    warning = Color(0xFFF59E0B),
    danger = Color(0xFFEF4444),
    info = Color(0xFF3B82F6),
    switchOn = Color(0xFF3482FF),
    switchOff = Color(0xFFE5E5E5),
    switchThumbOn = Color(0xFFFFFFFF),
    switchThumbOff = Color(0xFFFFFFFF),
    pressOverlay = Color.Black,
    pressOpacity = 0.08f,
    pressOverlayInverse = Color.White,
    pressOpacityInverse = 0.14f,
    isDark = false
)

val DarkNoScrollColors = NoScrollColors(
    background = Color(0xFF09090B),
    foreground = Color(0xFFFAFAFA),
    card = Color(0xFF1C1C1F),
    muted = Color(0xFF18181B),
    mutedForeground = Color(0xFFA1A1AA),
    border = Color(0xFF27272A),
    ring = Color(0xFFFAFAFA),
    success = Color(0xFF22C55E),
    warning = Color(0xFFF59E0B),
    danger = Color(0xFFEF4444),
    info = Color(0xFF3B82F6),
    switchOn = Color(0xFF277AF7),
    switchOff = Color(0xFF505050),
    switchThumbOn = Color(0xFFFFFFFF),
    switchThumbOff = Color(0xFFEEEEEE),
    pressOverlay = Color.White,
    pressOpacity = 0.10f,
    pressOverlayInverse = Color.Black,
    pressOpacityInverse = 0.22f,
    isDark = true
)
