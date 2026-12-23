package com.lafamilia.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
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

/** Nile headings: Amiri, a classic Naskh with calligraphic curves. */
val Amiri = FontFamily(
    Font(R.font.amiri_regular, FontWeight.Normal),
    Font(R.font.amiri_bold, FontWeight.Bold)
)

/** One variable font file, read at the weights the app uses. */
@OptIn(ExperimentalTextApi::class)
private fun variable(res: Int) = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { weight ->
        Font(res, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
    }
)

/** Nile body: Readex Pro, clear and calm. */
val ReadexPro = variable(R.font.readex_pro)

/** Circle headings: Lemonada, round and bouncy. */
val Lemonada = variable(R.font.lemonada)

/** Circle body: Baloo Bhaijaan 2, friendly for every age. */
val BalooBhaijaan = variable(R.font.baloo_bhaijaan2)

/** Ink headings: Reem Kufi, a clean geometric Kufi. */
val ReemKufi = variable(R.font.reem_kufi)

/** Ink body: IBM Plex Sans Arabic, plain and editorial. */
val PlexArabic = FontFamily(
    Font(R.font.plex_arabic_regular, FontWeight.Normal),
    Font(R.font.plex_arabic_medium, FontWeight.Medium),
    Font(R.font.plex_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.plex_arabic_bold, FontWeight.Bold)
)

/** Ink times and small labels: IBM Plex Mono (Arabic letters fall back to the body font). */
val PlexMono = FontFamily(Font(R.font.plex_mono_regular, FontWeight.Normal))

private val base = Typography()

/** The same type scale with a style's heading and body fonts. */
fun styleTypography(heading: FontFamily, headingWeight: FontWeight, body: FontFamily, small: FontFamily = body): Typography {
    fun TextStyle.h() = copy(fontFamily = heading, fontWeight = headingWeight)
    fun TextStyle.b() = copy(fontFamily = body)
    return Typography(
        displayLarge = base.displayLarge.h(),
        displayMedium = base.displayMedium.h(),
        displaySmall = base.displaySmall.h(),
        headlineLarge = base.headlineLarge.h(),
        headlineMedium = base.headlineMedium.h(),
        headlineSmall = base.headlineSmall.h(),
        // Screen titles in the top bar.
        titleLarge = base.titleLarge.h().copy(fontSize = 24.sp, lineHeight = 32.sp),
        titleMedium = base.titleMedium.b().copy(fontWeight = FontWeight.Medium),
        titleSmall = base.titleSmall.b(),
        bodyLarge = base.bodyLarge.b(),
        bodyMedium = base.bodyMedium.b(),
        bodySmall = base.bodySmall.b(),
        labelLarge = base.labelLarge.b(),
        labelMedium = base.labelMedium.b(),
        labelSmall = base.labelSmall.copy(fontFamily = small)
    )
}

val Typography = styleTypography(Lalezar, FontWeight.Normal, Rubik)
