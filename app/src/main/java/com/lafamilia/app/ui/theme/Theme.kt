package com.lafamilia.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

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

/**
 * App theme. Dynamic colour (Android 12+ wallpaper colours) is off by default
 * so the brand palette is what people see.
 */
@Composable
fun LaFamiliaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
