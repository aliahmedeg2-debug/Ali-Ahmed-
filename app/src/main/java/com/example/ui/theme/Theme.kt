package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.data.ChatSettings

val LocalRosChatPalette = staticCompositionLocalOf { buildRosChatPalette(false, "mono") }
val LocalChatSettings = staticCompositionLocalOf { ChatSettings() }

private val RosChatShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun RosChatTheme(
    settings: ChatSettings = ChatSettings(),
    overrideDark: Boolean? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = overrideDark ?: when (settings.theme) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }
    val palette = buildRosChatPalette(isDark, settings.accent)
    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = palette.mineStart,
            onPrimary = palette.mineInk,
            background = palette.bg,
            onBackground = palette.ink,
            surface = palette.panel,
            onSurface = palette.ink,
            surfaceVariant = palette.field,
            onSurfaceVariant = palette.muted,
            outline = palette.line,
            error = palette.danger
        )
    } else {
        lightColorScheme(
            primary = palette.mineStart,
            onPrimary = palette.mineInk,
            background = palette.bg,
            onBackground = palette.ink,
            surface = palette.panel,
            onSurface = palette.ink,
            surfaceVariant = palette.field,
            onSurfaceVariant = palette.muted,
            outline = palette.line,
            error = palette.danger
        )
    }

    CompositionLocalProvider(
        LocalRosChatPalette provides palette,
        LocalChatSettings provides settings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildRosChatTypography(settings.font, settings.fs, settings.weight),
            shapes = RosChatShapes,
            content = content
        )
    }
}
