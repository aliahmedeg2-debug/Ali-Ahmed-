package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

data class RosChatPalette(
    val isDark: Boolean,
    val bg: Color,
    val panel: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val theirs: Color,
    val theirsInk: Color,
    val mineStart: Color,
    val mineEnd: Color,
    val mineInk: Color,
    val field: Color,
    val chip: Color,
    val chipInk: Color,
    val orb1: Color,
    val orb2: Color,
    val danger: Color = Color(0xFFE5484D),
    val online: Color = Color(0xFF2FC790),
    val glassBgTop: Color,
    val glassBgBottom: Color,
    val glassBorder: Color,
    val lensBgTop: Color,
    val lensBgMid: Color,
    val lensBgBottom: Color,
    val lensBorder: Color,
    val tabInactive: Color
) {
    val mineBrush: Brush
        get() = Brush.linearGradient(colors = listOf(mineStart, mineEnd))
}

data class AccentSpec(
    val key: String,
    val label: String,
    val lightStart: Color,
    val lightEnd: Color,
    val lightInk: Color,
    val darkStart: Color,
    val darkEnd: Color,
    val darkInk: Color
) {
    fun swatchBrush(): Brush = Brush.linearGradient(listOf(lightStart, lightEnd))
}

val ACCENT_OPTIONS = listOf(
    AccentSpec(
        "mono", "Mono",
        Color(0xFF34343A), Color(0xFF0B0B0D), Color.White,
        Color(0xFFFAFAFA), Color(0xFFC4C4CC), Color(0xFF0B0B0D)
    ),
    AccentSpec(
        "blue", "Blue",
        Color(0xFF6A97FF), Color(0xFF2A4BD6), Color.White,
        Color(0xFF6A97FF), Color(0xFF2A4BD6), Color.White
    ),
    AccentSpec(
        "violet", "Violet",
        Color(0xFFA98BFF), Color(0xFF6A3CE0), Color.White,
        Color(0xFFA98BFF), Color(0xFF6A3CE0), Color.White
    ),
    AccentSpec(
        "green", "Green",
        Color(0xFF2FC790), Color(0xFF0B7F5A), Color.White,
        Color(0xFF2FC790), Color(0xFF0B7F5A), Color.White
    ),
    AccentSpec(
        "rose", "Rose",
        Color(0xFFFF7A9C), Color(0xFFD83A68), Color.White,
        Color(0xFFFF7A9C), Color(0xFFD83A68), Color.White
    ),
    AccentSpec(
        "amber", "Amber",
        Color(0xFFFFBE5C), Color(0xFFE0731E), Color.White,
        Color(0xFFFFBE5C), Color(0xFFE0731E), Color.White
    ),
    AccentSpec(
        "sky", "Sky",
        Color(0xFF59D0FF), Color(0xFF1C7FE0), Color.White,
        Color(0xFF59D0FF), Color(0xFF1C7FE0), Color.White
    )
)

val AVATAR_GRADIENTS: List<List<Color>> = listOf(
    listOf(Color(0xFF6B6B73), Color(0xFF0B0B0D)),
    listOf(Color(0xFF6A97FF), Color(0xFF2A4BD6)),
    listOf(Color(0xFFA98BFF), Color(0xFF6A3CE0)),
    listOf(Color(0xFF2FC790), Color(0xFF0B7F5A)),
    listOf(Color(0xFFFF7A9C), Color(0xFFD83A68)),
    listOf(Color(0xFFFFB35C), Color(0xFFE0641E))
)

val BANNER_GRADIENTS: List<List<Color>> = listOf(
    listOf(Color(0xFF0F2027), Color(0xFF2C5364)),
    listOf(Color(0xFFFF9A9E), Color(0xFFFAD0C4)),
    listOf(Color(0xFFA18CD1), Color(0xFFFBC2EB)),
    listOf(Color(0xFF43E97B), Color(0xFF38F9D7)),
    listOf(Color(0xFFF6D365), Color(0xFFFDA085)),
    listOf(Color(0xFF30CFD0), Color(0xFF330867))
)

fun buildRosChatPalette(isDark: Boolean, accentKey: String): RosChatPalette {
    val accent = ACCENT_OPTIONS.firstOrNull { it.key == accentKey } ?: ACCENT_OPTIONS.first()
    return if (isDark) {
        RosChatPalette(
            isDark = true,
            bg = Color(0xFF09090B),
            panel = Color(0xFF131316),
            ink = Color(0xFFF4F4F6),
            muted = Color(0xFF8D8D98),
            line = Color(0x14FFFFFF),
            theirs = Color(0xFF222227),
            theirsInk = Color(0xFFF4F4F6),
            mineStart = accent.darkStart,
            mineEnd = accent.darkEnd,
            mineInk = accent.darkInk,
            field = Color(0xFF1C1C21),
            chip = Color(0xFF34343B),
            chipInk = Color(0xFFECECF0),
            orb1 = Color(0xFF2C2C34),
            orb2 = Color(0xFF18181D),
            glassBgTop = Color(0x8C404050),
            glassBgBottom = Color(0x731E1E28),
            glassBorder = Color(0x28FFFFFF),
            lensBgTop = Color(0x57FFFFFF),
            lensBgMid = Color(0x1AFFFFFF),
            lensBgBottom = Color(0x33FFFFFF),
            lensBorder = Color(0x47FFFFFF),
            tabInactive = Color(0xFF9C9CA8)
        )
    } else {
        RosChatPalette(
            isDark = false,
            bg = Color(0xFFECECEF),
            panel = Color(0xFFFFFFFF),
            ink = Color(0xFF101012),
            muted = Color(0xFF7A7A85),
            line = Color(0x17101012),
            theirs = Color(0xFFF1F1F4),
            theirsInk = Color(0xFF101012),
            mineStart = accent.lightStart,
            mineEnd = accent.lightEnd,
            mineInk = accent.lightInk,
            field = Color(0xFFF1F1F4),
            chip = Color(0xFFDCDCE1),
            chipInk = Color(0xFF2A2A2E),
            orb1 = Color(0xFFFFFFFF),
            orb2 = Color(0xFFD2D2D9),
            glassBgTop = Color(0x99FFFFFF),
            glassBgBottom = Color(0x59FFFFFF),
            glassBorder = Color(0xB3FFFFFF),
            lensBgTop = Color(0xF2FFFFFF),
            lensBgMid = Color(0x8CFFFFFF),
            lensBgBottom = Color(0xBFFFFFFF),
            lensBorder = Color(0xE6FFFFFF),
            tabInactive = Color(0x8C101012)
        )
    }
}
