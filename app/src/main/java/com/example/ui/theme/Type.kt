package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val NunitoFamily = FontFamily(Font(R.font.nunito, FontWeight.Normal))
val CairoFamily = FontFamily(Font(R.font.cairo, FontWeight.Normal))

fun resolveFontFamily(fontKey: String): FontFamily = when (fontKey) {
    "sys" -> FontFamily.SansSerif
    "serif" -> FontFamily.Serif
    else -> NunitoFamily
}

fun resolveFontWeight(weightInt: Int): FontWeight = when (weightInt) {
    400 -> FontWeight.Normal
    700 -> FontWeight.ExtraBold
    else -> FontWeight.SemiBold
}

fun buildRosChatTypography(fontKey: String, baseSizeSp: Int, weightInt: Int): Typography {
    val family = resolveFontFamily(fontKey)
    val baseW = resolveFontWeight(weightInt)
    val fs = baseSizeSp.toFloat()
    return Typography(
        displaySmall = TextStyle(fontFamily = family, fontWeight = FontWeight.ExtraBold, fontSize = (fs + 14).sp, lineHeight = (fs + 18).sp, letterSpacing = (-0.5).sp),
        headlineMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.ExtraBold, fontSize = (fs + 10).sp, lineHeight = (fs + 14).sp, letterSpacing = (-0.3).sp),
        titleLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.ExtraBold, fontSize = (fs + 4).sp, lineHeight = (fs + 8).sp),
        titleMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = (fs + 1).sp, lineHeight = (fs + 5).sp),
        bodyLarge = TextStyle(fontFamily = family, fontWeight = baseW, fontSize = fs.sp, lineHeight = (fs * 1.45f).sp),
        bodyMedium = TextStyle(fontFamily = family, fontWeight = baseW, fontSize = (fs - 1.5f).sp, lineHeight = (fs * 1.35f).sp),
        labelLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = (fs - 2).sp),
        labelMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 12.sp),
        labelSmall = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 11.sp)
    )
}
