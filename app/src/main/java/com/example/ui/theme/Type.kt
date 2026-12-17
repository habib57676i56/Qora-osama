package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ArabicFontChoice

val AmiriFontFamily = FontFamily(Font(R.font.amiri, FontWeight.Normal))
val ScheherazadeFontFamily = FontFamily(Font(R.font.scheherazade_new, FontWeight.Normal))
val CairoFontFamily = FontFamily(Font(R.font.cairo, FontWeight.Normal))
val NotoNaskhFontFamily = FontFamily(Font(R.font.noto_naskh_arabic, FontWeight.Normal))
val PlusJakartaFontFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))

fun arabicFontFamilyFor(choice: ArabicFontChoice): FontFamily = when (choice) {
    ArabicFontChoice.AMIRI -> AmiriFontFamily
    ArabicFontChoice.SCHEHERAZADE -> ScheherazadeFontFamily
    ArabicFontChoice.NOTO_NASKH -> NotoNaskhFontFamily
    ArabicFontChoice.CAIRO -> CairoFontFamily
}

fun buildMushafTypography(arabicChoice: ArabicFontChoice): Typography {
    val uiArabic = CairoFontFamily
    val displayArabic = arabicFontFamilyFor(arabicChoice)
    return Typography(
        displayLarge = TextStyle(
            fontFamily = displayArabic,
            fontWeight = FontWeight.Bold,
            fontSize = 34.sp,
            lineHeight = 44.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayArabic,
            fontWeight = FontWeight.SemiBold,
            fontSize = 24.sp,
            lineHeight = 34.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = displayArabic,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 28.sp
        ),
        titleLarge = TextStyle(
            fontFamily = uiArabic,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            lineHeight = 26.sp
        ),
        titleMedium = TextStyle(
            fontFamily = uiArabic,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = displayArabic,
            fontWeight = FontWeight.Normal,
            fontSize = 18.sp,
            lineHeight = 30.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = uiArabic,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 21.sp
        ),
        labelLarge = TextStyle(
            fontFamily = uiArabic,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        labelMedium = TextStyle(
            fontFamily = PlusJakartaFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp
        ),
        labelSmall = TextStyle(
            fontFamily = uiArabic,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 15.sp
        )
    )
}
