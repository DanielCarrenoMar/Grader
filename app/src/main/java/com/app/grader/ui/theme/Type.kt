package com.app.grader.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.app.grader.R

val QuickSandsFont = FontFamily(
    Font(R.font.quicksand_regular, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.quicksand_medium, FontWeight.Medium, FontStyle.Normal),
    Font(R.font.quicksand_bold, FontWeight.Bold, FontStyle.Normal),
    Font(R.font.quicksand_semibold, FontWeight.SemiBold, FontStyle.Normal),
    Font(R.font.quicksand_light, FontWeight.Light, FontStyle.Normal),
)

// Set of Material typography styles
val Typography = Typography(
    headlineLarge = TextStyle(
        fontFamily = QuickSandsFont,
        fontWeight = FontWeight.Medium,
        fontSize = 48.sp,
        lineHeight = 54.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = QuickSandsFont,
        fontWeight = FontWeight.Medium,
        fontSize = 32.sp,
        lineHeight = 38.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = QuickSandsFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = QuickSandsFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = QuickSandsFont,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 24.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = QuickSandsFont,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = QuickSandsFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 20.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = QuickSandsFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 24.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = QuickSandsFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 24.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = QuickSandsFont,
        fontWeight = FontWeight.Light,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = QuickSandsFont,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = QuickSandsFont,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    )
)