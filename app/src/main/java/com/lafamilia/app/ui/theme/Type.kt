package com.lafamilia.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lafamilia.app.R

/** Headings: Lalezar, bold like a hand-painted Cairo shop sign. One weight only. */
val Lalezar = FontFamily(Font(R.font.lalezar_regular, FontWeight.Normal))

/** Everything else: Rubik, soft and round. */
val Rubik = FontFamily(
    Font(R.font.rubik_regular, FontWeight.Normal),
    Font(R.font.rubik_medium, FontWeight.Medium),
    Font(R.font.rubik_semibold, FontWeight.SemiBold),
    Font(R.font.rubik_bold, FontWeight.Bold)
)

/** Fridge notes: Aref Ruqaa, like a note written in Ruqaa handwriting. */
val ArefRuqaa = FontFamily(
    Font(R.font.aref_ruqaa_regular, FontWeight.Normal),
    Font(R.font.aref_ruqaa_bold, FontWeight.Bold)
)

private val base = Typography()

private fun TextStyle.heading() = copy(fontFamily = Lalezar, fontWeight = FontWeight.Normal)
private fun TextStyle.body() = copy(fontFamily = Rubik)

val Typography = Typography(
    displayLarge = base.displayLarge.heading(),
    displayMedium = base.displayMedium.heading(),
    displaySmall = base.displaySmall.heading(),
    headlineLarge = base.headlineLarge.heading(),
    headlineMedium = base.headlineMedium.heading(),
    headlineSmall = base.headlineSmall.heading(),
    // Screen titles in the top bar.
    titleLarge = base.titleLarge.heading().copy(fontSize = 24.sp, lineHeight = 32.sp),
    titleMedium = base.titleMedium.body().copy(fontWeight = FontWeight.Medium),
    titleSmall = base.titleSmall.body(),
    bodyLarge = base.bodyLarge.body(),
    bodyMedium = base.bodyMedium.body(),
    bodySmall = base.bodySmall.body(),
    labelLarge = base.labelLarge.body(),
    labelMedium = base.labelMedium.body(),
    labelSmall = base.labelSmall.body()
)
