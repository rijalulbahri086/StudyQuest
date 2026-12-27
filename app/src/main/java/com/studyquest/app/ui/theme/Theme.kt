package com.studyquest.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val RpgBackground = Color(0xFF0D0B1A)
val RpgSurface = Color(0xFF171429)
val RpgSurfaceVariant = Color(0xFF231F3D)
val RpgPurple = Color(0xFF8B5CF6)
val RpgPurpleLight = Color(0xFFC4B5FD)
val RpgGold = Color(0xFFFACC15)
val RpgCrimson = Color(0xFFEF4444)
val RpgCyan = Color(0xFF22D3EE)
val RpgEmerald = Color(0xFF10B981)
val RpgTextPrimary = Color(0xFFF8FAFC)
val RpgTextSecondary = Color(0xFFA5A3C2)

private val StudyQuestColorScheme = darkColorScheme(
    primary = RpgPurple,
    onPrimary = Color.White,
    secondary = RpgGold,
    onSecondary = Color(0xFF1E1B2E),
    tertiary = RpgCyan,
    background = RpgBackground,
    onBackground = RpgTextPrimary,
    surface = RpgSurface,
    onSurface = RpgTextPrimary,
    surfaceVariant = RpgSurfaceVariant,
    onSurfaceVariant = RpgTextSecondary,
    error = RpgCrimson
)

@Composable
fun StudyQuestTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StudyQuestColorScheme,
        content = content
    )
}
