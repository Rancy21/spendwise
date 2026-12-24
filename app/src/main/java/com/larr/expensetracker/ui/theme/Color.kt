package com.larr.expensetracker.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light
val LightBackground = Color(0xFFF7F9F8)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF17211D)
val LightSurfaceVariant = Color(0xFFE4EBE7)
val LightOnSurfaceVariant = Color(0xFF414B46)
val LightPrimary = Color(0xFF17624A)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFCDEBDD)
val LightOnPrimaryContainer = Color(0xFF062B1F)
val LightSecondary = Color(0xFF4E635A)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFD3E8DC)
val LightOnSecondaryContainer = Color(0xFF0B1F17)
val LightTertiary = Color(0xFF3E6374)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFC2E8FB)
val LightOnTertiaryContainer = Color(0xFF001F2A)
val LightError = Color(0xFFB3261E)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFF9DEDC)
val LightOnErrorContainer = Color(0xFF410E0B)
val LightOutline = Color(0xFF717974)
val LightOutlineVariant = Color(0xFFC1C9C3)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF1F5F3)
val LightSurfaceContainer = Color(0xFFEBF0ED)
val LightSurfaceContainerHigh = Color(0xFFE5EBE8)
val LightSurfaceContainerHighest = Color(0xFFDFE5E2)
val LightInverseSurface = Color(0xFF2C322F)
val LightInverseOnSurface = Color(0xFFEDF2EF)
val LightInversePrimary = Color(0xFF7FD4B2)

// Dark
val DarkBackground = Color(0xFF101513)
val DarkSurface = Color(0xFF1A211E)
val DarkOnSurface = Color(0xFFE3EAE6)
val DarkSurfaceVariant = Color(0xFF3F4944)
val DarkOnSurfaceVariant = Color(0xFFBFC9C3)
val DarkPrimary = Color(0xFF7FD4B2)
val DarkOnPrimary = Color(0xFF00382A)
val DarkPrimaryContainer = Color(0xFF0F4D3A)
val DarkOnPrimaryContainer = Color(0xFFCDEBDD)
val DarkSecondary = Color(0xFFB3CCBE)
val DarkOnSecondary = Color(0xFF1E352B)
val DarkSecondaryContainer = Color(0xFF344C41)
val DarkOnSecondaryContainer = Color(0xFFCEE8DA)
val DarkTertiary = Color(0xFFA6CCDF)
val DarkOnTertiary = Color(0xFF073544)
val DarkTertiaryContainer = Color(0xFF254B5B)
val DarkOnTertiaryContainer = Color(0xFFC2E8FB)
val DarkError = Color(0xFFF2B8B5)
val DarkOnError = Color(0xFF601410)
val DarkErrorContainer = Color(0xFF8C1D18)
val DarkOnErrorContainer = Color(0xFFF9DEDC)
val DarkOutline = Color(0xFF89938E)
val DarkOutlineVariant = Color(0xFF3F4944)
val DarkSurfaceContainerLowest = Color(0xFF0B0F0E)
val DarkSurfaceContainerLow = Color(0xFF171D1B)
val DarkSurfaceContainer = Color(0xFF1A211E)
val DarkSurfaceContainerHigh = Color(0xFF232B28)
val DarkSurfaceContainerHighest = Color(0xFF2A332F)
val DarkInverseSurface = Color(0xFFE3EAE6)
val DarkInverseOnSurface = Color(0xFF2C322F)
val DarkInversePrimary = Color(0xFF17624A)

/** Colours tied to a single account. The account name is always shown next to them. */
@Immutable
data class AccountColors(
    val accent: Color,
    val container: Color,
    val onContainer: Color
)

@Immutable
data class AccountPalette(
    val cash: AccountColors,
    val momo: AccountColors
)

val LightAccountPalette = AccountPalette(
    cash = AccountColors(
        accent = Color(0xFF8A5300),
        container = Color(0xFFFFE8C7),
        onContainer = Color(0xFF3D2400)
    ),
    momo = AccountColors(
        accent = Color(0xFF2350A8),
        container = Color(0xFFDCE6FF),
        onContainer = Color(0xFF0B2558)
    )
)

val DarkAccountPalette = AccountPalette(
    cash = AccountColors(
        accent = Color(0xFFF5BD6B),
        container = Color(0xFF4A2F00),
        onContainer = Color(0xFFFFDEA8)
    ),
    momo = AccountColors(
        accent = Color(0xFFA9C4FF),
        container = Color(0xFF173A7A),
        onContainer = Color(0xFFDAE3FF)
    )
)
