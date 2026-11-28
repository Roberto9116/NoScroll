package com.noscroll.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

data class NoScrollShapes(
    val card: RoundedCornerShape = RoundedCornerShape(24.dp),
    val section: RoundedCornerShape = RoundedCornerShape(8.dp),
    val input: RoundedCornerShape = RoundedCornerShape(16.dp),
    val button: RoundedCornerShape = RoundedCornerShape(8.dp),
    val onboardingCta: RoundedCornerShape = RoundedCornerShape(12.dp),
    val sheet: RoundedCornerShape = RoundedCornerShape(0.dp),
    val dialog: RoundedCornerShape = RoundedCornerShape(16.dp),
    val small: RoundedCornerShape = RoundedCornerShape(6.dp)
)

fun materialShapes(ns: NoScrollShapes): Shapes = Shapes(
    extraSmall = ns.small,
    small = ns.button,
    medium = ns.input,
    large = ns.card,
    extraLarge = ns.card
)
