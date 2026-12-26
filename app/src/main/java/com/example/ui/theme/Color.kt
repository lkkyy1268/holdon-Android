package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Dynamic theme-aware aliases mapped directly to MaterialTheme.colorScheme so every screen recolors instantly.
val ObsidianBackground: Color
    @Composable get() = MaterialTheme.colorScheme.background

val ObsidianSurface: Color
    @Composable get() = MaterialTheme.colorScheme.surface

val ObsidianSurfaceHigh: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceVariant

val ObsidianSurfaceHighest: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceContainerHighest

val ObsidianOutline: Color
    @Composable get() = MaterialTheme.colorScheme.outline

val ObsidianOutlineSubtle: Color
    @Composable get() = MaterialTheme.colorScheme.outlineVariant

// Primary / Secondary / Tertiary accents driven by the active CustomPaletteConfig
val CobaltPrimary: Color
    @Composable get() = MaterialTheme.colorScheme.primary

val OnCobaltPrimary: Color
    @Composable get() = MaterialTheme.colorScheme.onPrimary

val AmberSecondary: Color
    @Composable get() = MaterialTheme.colorScheme.secondary

val OnAmberSecondary: Color
    @Composable get() = MaterialTheme.colorScheme.onSecondary

val EmeraldTertiary: Color
    @Composable get() = MaterialTheme.colorScheme.tertiary

// Platform Semantic Badge Colors (fixed for quick recognition across themes)
val PlatformInstagram = Color(0xFFE85D75)
val PlatformThreads = Color(0xFFE5E7EB)
val PlatformYouTube = Color(0xFFFF5252)
val PlatformWeb = Color(0xFF7B9AFF)
val PlatformNote = Color(0xFFF5B942)

// Preset collection accents
val CollectionPaletteHex = listOf(
    "#7B9AFF", // Cobalt
    "#F5B942", // Amber
    "#E85D75", // Rose
    "#4ADE80", // Emerald
    "#38BDF8", // Sky
    "#FB923C", // Sunset
)
