package com.lafamilia.app.ui.theme

import androidx.annotation.DrawableRes
import com.lafamilia.app.R

import android.app.Activity
import android.os.Build
import android.view.Window
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lafamilia.app.data.settings.AppStyle

private val LightColors = lightColorScheme(
    primary = BaytTerracotta,
    onPrimary = Color.White,
    primaryContainer = BaytTerracottaContainer,
    onPrimaryContainer = BaytOnTerracottaContainer,
    secondary = BaytOlive,
    onSecondary = Color.White,
    secondaryContainer = BaytOliveContainer,
    onSecondaryContainer = BaytOnOliveContainer,
    tertiary = BaytSaffronText,
    onTertiary = Color.White,
    tertiaryContainer = BaytSaffron,
    onTertiaryContainer = BaytOnSaffron,
    background = BaytSand,
    onBackground = BaytCoffee,
    surface = BaytSand,
    onSurface = BaytCoffee,
    surfaceVariant = BaytSandDeep,
    onSurfaceVariant = BaytCoffeeMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = BaytCard,
    surfaceContainer = BaytCard,
    surfaceContainerHigh = BaytSandDeep,
    surfaceContainerHighest = BaytSandDeeper,
    outline = BaytOutline,
    outlineVariant = BaytLine,
    error = BaytError,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = BaytClay,
    onPrimary = BaytNight,
    primaryContainer = BaytClayContainer,
    onPrimaryContainer = BaytOnClayContainer,
    secondary = BaytSage,
    onSecondary = BaytNight,
    secondaryContainer = BaytSageContainer,
    onSecondaryContainer = BaytOliveContainer,
    tertiary = BaytSaffronNight,
    onTertiary = BaytNight,
    tertiaryContainer = BaytSaffronNightContainer,
    onTertiaryContainer = Color(0xFFFFDFA6),
    background = BaytNight,
    onBackground = BaytCream,
    surface = BaytNight,
    onSurface = BaytCream,
    surfaceVariant = BaytNightCardHigh,
    onSurfaceVariant = BaytCreamMuted,
    surfaceContainerLowest = BaytNightLowest,
    surfaceContainerLow = BaytNightCard,
    surfaceContainer = BaytNightCard,
    surfaceContainerHigh = BaytNightCardHigh,
    surfaceContainerHighest = BaytNightCardHighest,
    outline = BaytNightOutline,
    outlineVariant = BaytNightCardHighest,
    error = BaytErrorNight,
    onError = BaytNight
)

/** The parts of a style that are not in Material's colours and fonts. */
@Immutable
data class StyleExtras(
    /** Font of the fridge notes. */
    val noteFont: FontFamily,
    /** Corner of cards, list rows and buttons. */
    val corner: Dp,
    /** Badge colour behind the logo (the launcher icon's background). */
    val logo: Color,
    /** The logo drawing: the same one as this style's launcher icon. */
    @DrawableRes val logoArt: Int,
    /** Which style is on: some screens are laid out differently per style. */
    val style: AppStyle = AppStyle.BAYT
)

val LocalStyle = staticCompositionLocalOf { StyleExtras(ArefRuqaa, 20.dp, BaytTerracotta, R.drawable.ic_launcher_foreground) }

private class StyleSet(val light: ColorScheme, val dark: ColorScheme, val type: Typography, val extras: StyleExtras)

private val styles = mapOf(
    AppStyle.BAYT to StyleSet(LightColors, DarkColors, Typography, StyleExtras(ArefRuqaa, 20.dp, BaytTerracotta, R.drawable.ic_launcher_foreground)),
    AppStyle.NILE to StyleSet(
        NileMorning, NileNight, styleTypography(Amiri, FontWeight.Bold, ReadexPro),
        StyleExtras(Amiri, 16.dp, Color(0xFF0C1D2A), R.drawable.ic_launcher_nile_foreground, AppStyle.NILE)
    ),
    AppStyle.CIRCLE to StyleSet(
        CircleDay, CircleNight, styleTypography(Lemonada, FontWeight.SemiBold, BalooBhaijaan),
        StyleExtras(BalooBhaijaan, 26.dp, Color(0xFFFFEBDD), R.drawable.ic_launcher_circle_foreground, AppStyle.CIRCLE)
    ),
    AppStyle.INK to StyleSet(
        InkPaper, InkNight, styleTypography(ReemKufi, FontWeight.SemiBold, PlexArabic, small = PlexMono),
        StyleExtras(PlexArabic, 10.dp, Color(0xFF121212), R.drawable.ic_launcher_ink_foreground, AppStyle.INK)
    )
)

/** Colours and fonts of a style, so Settings can show each choice in its own look. */
fun stylePreview(style: AppStyle, dark: Boolean): Pair<ColorScheme, Typography> =
    styles.getValue(style).let { (if (dark) it.dark else it.light) to it.type }

/**
 * App theme: the chosen style in its light or dark version. Dynamic colour (Android 12+
 * wallpaper colours) is off by default so the style's own palette is what people see.
 */
@Composable
fun LaFamiliaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    style: AppStyle = AppStyle.BAYT,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val set = styles.getValue(style)
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> set.dark
        else -> set.light
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(darkTheme) {
            SystemBarIcons.darkTheme = darkTheme
            (view.context as? Activity)?.window?.let(SystemBarIcons::apply)
            onDispose {}
        }
    }

    CompositionLocalProvider(LocalStyle provides set.extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = set.type,
            content = content
        )
    }
}

/**
 * Status and navigation bar icon colour. It follows the theme picked in Settings (not the phone's),
 * and a screen with a coloured header picks the icon colour that reads on it while it shows.
 */
internal object SystemBarIcons {
    var darkTheme = false

    /** Screens showing a coloured header behind the status bar, and whether its icons should be dark. */
    var headerScreens = 0
    var headerWantsDarkIcons = false

    fun apply(window: Window) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = if (headerScreens > 0) headerWantsDarkIcons else !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }
}
