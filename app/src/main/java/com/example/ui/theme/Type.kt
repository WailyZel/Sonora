package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.unit.sp
import com.example.R

// All three families cover Cyrillic, so Russian text never falls back to the system font.
private val SerifFontFamily = FontFamily(Font(R.font.old_standard))

private val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold)
)

private val DotFontFamily = FontFamily(Font(R.font.handjet_dot))

private fun serif(size: Int, line: Int) = TextStyle(
    fontFamily = SerifFontFamily,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = (-0.3).sp,
    textGeometricTransform = TextGeometricTransform(scaleX = 0.86f)
)

private fun inter(size: Float, line: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = InterFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp
)

/** Dot-matrix style for short uppercase labels and numbers. Unreadable below about 14sp. */
fun dotTextStyle(size: Int = 16) = TextStyle(
    fontFamily = DotFontFamily,
    fontSize = size.sp,
    lineHeight = (size * 1.1f).sp,
    letterSpacing = 0.4.sp
)

val SonoraTypography = Typography(
    displaySmall = serif(36, 40),
    headlineMedium = serif(30, 35),
    headlineSmall = serif(26, 31),
    titleLarge = inter(17f, 22, FontWeight.Medium),
    titleMedium = inter(15f, 20, FontWeight.Medium),
    bodyLarge = inter(15f, 21),
    bodyMedium = inter(13f, 18),
    labelLarge = inter(14f, 18, FontWeight.Medium),
    labelMedium = inter(12f, 16, FontWeight.Medium),
    labelSmall = inter(11.5f, 15)
)
