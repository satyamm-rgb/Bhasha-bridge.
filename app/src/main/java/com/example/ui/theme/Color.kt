package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Brand Palette — Royal Indigo, Electric Violet & Pure Porcelain
val BrandIndigo = Color(0xFF2B4EFF)
val BrandIndigoDark = Color(0xFF1D38D8)
val BrandViolet = Color(0xFF6D28D9)
val BrandVioletLight = Color(0xFF8B5CF6)
val BrandPeriwinkle = Color(0xFF8BA2FF)
val BrandLavender = Color(0xFFC4B5FD)

// Light Theme Surfaces & Neutrals
val LightBackground = Color(0xFFF6F8FF)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEEF2FF)
val LightSurfaceContainer = Color(0xFFE5EBFF)
val LightOnBackground = Color(0xFF0F172A)
val LightOnSurface = Color(0xFF0F172A)
val LightOnSurfaceVariant = Color(0xFF475569)
val LightOutline = Color(0xFFCBD5E1)
val LightOutlineVariant = Color(0xFFE2E8F8)

// Dark Theme Surfaces & Neutrals
val DarkBackground = Color(0xFF0B1020)
val DarkSurface = Color(0xFF12192E)
val DarkSurfaceVariant = Color(0xFF1A2340)
val DarkSurfaceContainer = Color(0xFF212C4E)
val DarkOnBackground = Color(0xFFF1F5F9)
val DarkOnSurface = Color(0xFFF1F5F9)
val DarkOnSurfaceVariant = Color(0xFFA6B4D0)
val DarkOutline = Color(0xFF334166)
val DarkOutlineVariant = Color(0xFF232F52)

// Semantic Accent Colors
val AccentEmerald = Color(0xFF10B981)
val AccentEmeraldContainerLight = Color(0xFFD1FAE5)
val AccentEmeraldContainerDark = Color(0xFF064E3B)

val AccentAmber = Color(0xFFF59E0B)
val AccentAmberContainerLight = Color(0xFFFEF3C7)
val AccentAmberContainerDark = Color(0xFF78350F)

val AccentRose = Color(0xFFEF4444)
val AccentRoseContainerLight = Color(0xFFFEE2E2)
val AccentRoseContainerDark = Color(0xFF7F1D1D)

// Brand Gradient Helpers
val BrandHeroGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF243BFF), Color(0xFF5B35E5), Color(0xFF7C3AED))
)

val BrandCardAccentGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF2B4EFF), Color(0xFF6D28D9))
)

val PersonAGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF2B4EFF), Color(0xFF3B82F6))
)

val PersonBGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF6D28D9), Color(0xFF9333EA))
)
