package com.kraftonjunlge5zz.randomfitness.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// 앱 아이콘의 주황을 강조색으로 쓰고, 나머지는 유리 배경과 어울리는 청록·푸른 계열로 둔다.
val DarkColors = darkColorScheme(
    primary = Color(0xFFFFA388),
    onPrimary = Color(0xFF431104),
    primaryContainer = Color(0xFF7A2C14),
    onPrimaryContainer = Color(0xFFFFDBD0),
    tertiaryContainer = Color(0xFF0F4F4A),
    onTertiaryContainer = Color(0xFFB4F1EA),
    background = Color(0xFF0A1219),
    onBackground = Color(0xFFF1F5F8),
    surface = Color(0xFF0F1922),
    onSurface = Color(0xFFF1F5F8),
    onSurfaceVariant = Color(0xFFCBD6DF),
    surfaceContainerHigh = Color(0xFF16232E),
    surfaceContainerHighest = Color(0xFF223241),
    outline = Color(0xFF8A9AA8),
    error = Color(0xFFFFB4AB),
)

val LightColors = lightColorScheme(
    primary = Color(0xFFB2370F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDBD0),
    onPrimaryContainer = Color(0xFF3B0A00),
    tertiaryContainer = Color(0xFFB4F1EA),
    onTertiaryContainer = Color(0xFF00201D),
    background = Color(0xFFEAF1F6),
    onBackground = Color(0xFF121A20),
    surface = Color(0xFFF7FAFC),
    onSurface = Color(0xFF121A20),
    onSurfaceVariant = Color(0xFF3C4A55),
    surfaceContainerHigh = Color(0xFFF1F6F9),
    surfaceContainerHighest = Color(0xFFDFE8EE),
    outline = Color(0xFF66757F),
    error = Color(0xFFBA1A1A),
)
