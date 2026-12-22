import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';

/// "Bayt": a warm family kitchen. The same colours as the Android app
/// (app/src/main/java/.../ui/theme/Color.kt), so both apps look like one product.
class FamilyColors {
  // Light: terracotta, olive and saffron on sand.
  static const primaryLight = Color(0xFFB4492F);
  static const onPrimaryLight = Color(0xFFFFFFFF);
  static const primaryContainerLight = Color(0xFFF8D9CF);
  static const onPrimaryContainerLight = Color(0xFF3B0F05);
  static const secondaryLight = Color(0xFF3F6B5A);
  static const secondaryContainerLight = Color(0xFFD3E6DB);
  static const tertiaryLight = Color(0xFF7D5200);
  static const saffron = Color(0xFFE2A33B);
  static const backgroundLight = Color(0xFFF6EEE3);
  static const cardLight = Color(0xFFFFFDF9);
  static const surfaceVariantLight = Color(0xFFEFE3D3);
  static const textLight = Color(0xFF2A1E17);
  static const mutedLight = Color(0xFF6B5A4E);
  static const lineLight = Color(0xFFE6D8C6);
  static const corkLight = Color(0xFFE9DCCB);

  // Dark: coffee browns (never pure black) and a softer clay.
  static const primaryDark = Color(0xFFE07A5F);
  static const onPrimaryDark = Color(0xFF1E1712);
  static const primaryContainerDark = Color(0xFF6E2C1C);
  static const onPrimaryContainerDark = Color(0xFFFFDBD1);
  static const secondaryDark = Color(0xFF7FA894);
  static const secondaryContainerDark = Color(0xFF2F4A3E);
  static const tertiaryDark = Color(0xFFE9B65A);
  static const backgroundDark = Color(0xFF1E1712);
  static const cardDark = Color(0xFF2A211A);
  static const surfaceVariantDark = Color(0xFF352A21);
  static const textDark = Color(0xFFF3E9DD);
  static const mutedDark = Color(0xFFBFAE9E);
  static const lineDark = Color(0xFF3D3128);
  static const corkDark = Color(0xFF3A2E25);

  /// Fridge-note papers: the same by day and night, like real notes under a lamp.
  static const notePapers = [Color(0xFFFBE7A6), Color(0xFFF4C9B8), Color(0xFFCFE3C8), Color(0xFFD9E2F5)];
  static const noteInk = Color(0xFF2B1E12);
}

/// Headings: Lalezar. Body: Rubik. Fridge notes: Aref Ruqaa. All bundled, so they work offline.
class FamilyFonts {
  static const heading = 'Lalezar';
  static const body = 'Rubik';
  static const note = 'ArefRuqaa';
}

ThemeData _build(Brightness brightness) {
  final dark = brightness == Brightness.dark;
  final scheme = ColorScheme.fromSeed(seedColor: FamilyColors.primaryLight, brightness: brightness).copyWith(
    primary: dark ? FamilyColors.primaryDark : FamilyColors.primaryLight,
    onPrimary: dark ? FamilyColors.onPrimaryDark : FamilyColors.onPrimaryLight,
    primaryContainer: dark ? FamilyColors.primaryContainerDark : FamilyColors.primaryContainerLight,
    onPrimaryContainer: dark ? FamilyColors.onPrimaryContainerDark : FamilyColors.onPrimaryContainerLight,
    secondary: dark ? FamilyColors.secondaryDark : FamilyColors.secondaryLight,
    onSecondary: dark ? FamilyColors.backgroundDark : Colors.white,
    secondaryContainer: dark ? FamilyColors.secondaryContainerDark : FamilyColors.secondaryContainerLight,
    tertiary: dark ? FamilyColors.tertiaryDark : FamilyColors.tertiaryLight,
    surface: dark ? FamilyColors.backgroundDark : FamilyColors.backgroundLight,
    onSurface: dark ? FamilyColors.textDark : FamilyColors.textLight,
    onSurfaceVariant: dark ? FamilyColors.mutedDark : FamilyColors.mutedLight,
    surfaceContainerLow: dark ? FamilyColors.cardDark : FamilyColors.cardLight,
    surfaceContainer: dark ? FamilyColors.cardDark : FamilyColors.cardLight,
    surfaceContainerHigh: dark ? FamilyColors.surfaceVariantDark : FamilyColors.surfaceVariantLight,
    surfaceContainerHighest: dark ? FamilyColors.surfaceVariantDark : FamilyColors.surfaceVariantLight,
    outlineVariant: dark ? FamilyColors.lineDark : FamilyColors.lineLight,
    error: dark ? const Color(0xFFFF9C85) : const Color(0xFFA3321C),
  );
  final base = ThemeData(useMaterial3: true, colorScheme: scheme, fontFamily: FamilyFonts.body);
  TextStyle? heading(TextStyle? s) => s?.copyWith(fontFamily: FamilyFonts.heading, fontWeight: FontWeight.w400);
  final text = base.textTheme;
  return base.copyWith(
    scaffoldBackgroundColor: scheme.surface,
    textTheme: text.copyWith(
      displayLarge: heading(text.displayLarge),
      displayMedium: heading(text.displayMedium),
      displaySmall: heading(text.displaySmall),
      headlineLarge: heading(text.headlineLarge),
      headlineMedium: heading(text.headlineMedium),
      headlineSmall: heading(text.headlineSmall),
      titleLarge: heading(text.titleLarge)?.copyWith(fontSize: 24),
    ),
    appBarTheme: AppBarTheme(
      backgroundColor: scheme.surface,
      surfaceTintColor: Colors.transparent,
      // Clear system bars: the page colour shows behind the clock and the gesture bar.
      systemOverlayStyle: SystemUiOverlayStyle(
        statusBarColor: Colors.transparent,
        statusBarIconBrightness: dark ? Brightness.light : Brightness.dark,
        statusBarBrightness: brightness,
        systemNavigationBarColor: Colors.transparent,
        systemNavigationBarIconBrightness: dark ? Brightness.light : Brightness.dark,
        systemNavigationBarContrastEnforced: false,
      ),
      titleTextStyle: heading(text.titleLarge)?.copyWith(fontSize: 26, color: scheme.onSurface),
    ),
    cardTheme: CardThemeData(
      color: scheme.surfaceContainerLow,
      elevation: 0,
      margin: const EdgeInsets.symmetric(horizontal: 12, vertical: 4),
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20)),
    ),
    // Soft rounded fields filled with the card colour, like La Familia's login.
    inputDecorationTheme: InputDecorationTheme(
      filled: true,
      fillColor: scheme.surfaceContainerLow,
      border: OutlineInputBorder(borderRadius: BorderRadius.circular(20)),
      enabledBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(20),
        borderSide: BorderSide(color: scheme.outlineVariant),
      ),
      focusedBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(20),
        borderSide: BorderSide(color: scheme.primary, width: 2),
      ),
    ),
    filledButtonTheme: FilledButtonThemeData(
      style: FilledButton.styleFrom(
        // Tall but not forced full width (a full-width minimum breaks buttons inside a Row).
        minimumSize: const Size(64, 56),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20)),
        textStyle: const TextStyle(fontFamily: FamilyFonts.body, fontSize: 16, fontWeight: FontWeight.w500),
      ),
    ),
    floatingActionButtonTheme: FloatingActionButtonThemeData(
      backgroundColor: scheme.primary,
      foregroundColor: scheme.onPrimary,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20)),
    ),
  );
}

final ThemeData lightTheme = _build(Brightness.light);
final ThemeData darkTheme = _build(Brightness.dark);
