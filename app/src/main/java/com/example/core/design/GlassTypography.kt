package com.example.core.design

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val GlassFontFamily = FontFamily.SansSerif

object GlassTextStyles {
    val LargeTitle = TextStyle(
        fontFamily = GlassFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    )
    val NavTitle = TextStyle(
        fontFamily = GlassFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp
    )
    val SectionHeader = TextStyle(
        fontFamily = GlassFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    )
    val RowTitle = TextStyle(
        fontFamily = GlassFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.15).sp
    )
    val RowValue = TextStyle(
        fontFamily = GlassFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.1).sp
    )
    val RowSubtitle = TextStyle(
        fontFamily = GlassFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 17.sp
    )
    val DialogTitle = TextStyle(
        fontFamily = GlassFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp
    )
    val DialogOption = TextStyle(
        fontFamily = GlassFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
    )
    val NavLabel = TextStyle(
        fontFamily = GlassFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 13.sp
    )
    val KeypadDigit = TextStyle(
        fontFamily = GlassFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 33.sp,
        lineHeight = 36.sp
    )
    val KeypadLetters = TextStyle(
        fontFamily = GlassFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        letterSpacing = 1.4.sp
    )
}

val GlassMaterialTypography = Typography(
    displaySmall = GlassTextStyles.LargeTitle,
    titleLarge = GlassTextStyles.NavTitle,
    titleMedium = GlassTextStyles.DialogTitle,
    bodyLarge = GlassTextStyles.RowTitle,
    bodyMedium = GlassTextStyles.RowValue,
    bodySmall = GlassTextStyles.RowSubtitle,
    labelMedium = GlassTextStyles.SectionHeader,
    labelSmall = GlassTextStyles.NavLabel
)
