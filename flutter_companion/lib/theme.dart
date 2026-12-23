import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';

/// The look of the app. The same four styles as La Familia (ui/theme/StyleColors.kt), each with a
/// light and a dark version, so both apps look like one product whichever style is picked.
enum AppStyle { bayt, nile, circle, ink }

/// One version (light or dark) of a style's colours.
class Palette {
  const Palette({
    required this.primary,
    required this.onPrimary,
    required this.primaryContainer,
    required this.onPrimaryContainer,
    required this.secondary,
    required this.onSecondary,
    required this.secondaryContainer,
    required this.onSecondaryContainer,
    required this.tertiary,
    required this.tertiaryContainer,
    required this.onTertiaryContainer,
    required this.background,
    required this.card,
    required this.cardHigh,
    required this.text,
    required this.muted,
    required this.line,
    required this.error,
    required this.cork,
  });

  final Color primary, onPrimary, primaryContainer, onPrimaryContainer;
  final Color secondary, onSecondary, secondaryContainer, onSecondaryContainer;
  final Color tertiary, tertiaryContainer, onTertiaryContainer;
  final Color background, card, cardHigh, text, muted, line, error;

  /// Behind the fridge notes.
  final Color cork;
}

/// A style: its two palettes, its fonts and how round its corners are. All fonts are bundled, so they work offline.
class StyleSpec {
  const StyleSpec({
    required this.light,
    required this.dark,
    required this.heading,
    required this.headingWeight,
    required this.body,
    required this.note,
    required this.corner,
    this.small,
  });

  final Palette light, dark;
  final String heading, body, note;
  final String? small;
  final FontWeight headingWeight;
  final double corner;
}

class FamilyColors {
  // Bayt, kept by name because the board logo uses them.
  static const secondaryLight = Color(0xFF3F6B5A);
  static const cardLight = Color(0xFFFFFDF9);
  static const saffron = Color(0xFFE2A33B);

  /// Fridge-note papers: the same in every style, by day and night, like real notes under a lamp.
  static const notePapers = [Color(0xFFFBE7A6), Color(0xFFF4C9B8), Color(0xFFCFE3C8), Color(0xFFD9E2F5)];
  static const noteInk = Color(0xFF2B1E12);
}

const styles = <AppStyle, StyleSpec>{
  // "Bayt": a warm family kitchen. Terracotta, olive and saffron on sand; coffee browns at night.
  AppStyle.bayt: StyleSpec(
    heading: 'Lalezar',
    headingWeight: FontWeight.w400,
    body: 'Rubik',
    note: 'ArefRuqaa',
    corner: 20,
    light: Palette(
      primary: Color(0xFFB4492F),
      onPrimary: Color(0xFFFFFFFF),
      primaryContainer: Color(0xFFF8D9CF),
      onPrimaryContainer: Color(0xFF3B0F05),
      secondary: Color(0xFF3F6B5A),
      onSecondary: Color(0xFFFFFFFF),
      secondaryContainer: Color(0xFFD3E6DB),
      onSecondaryContainer: Color(0xFF0F2A20),
      tertiary: Color(0xFF7D5200),
      tertiaryContainer: Color(0xFFE2A33B),
      onTertiaryContainer: Color(0xFF2A1A00),
      background: Color(0xFFF6EEE3),
      card: Color(0xFFFFFDF9),
      cardHigh: Color(0xFFEFE3D3),
      text: Color(0xFF2A1E17),
      muted: Color(0xFF6B5A4E),
      line: Color(0xFFE6D8C6),
      error: Color(0xFFA3321C),
      cork: Color(0xFFE9DCCB),
    ),
    dark: Palette(
      primary: Color(0xFFE07A5F),
      onPrimary: Color(0xFF1E1712),
      primaryContainer: Color(0xFF6E2C1C),
      onPrimaryContainer: Color(0xFFFFDBD1),
      secondary: Color(0xFF7FA894),
      onSecondary: Color(0xFF1E1712),
      secondaryContainer: Color(0xFF2F4A3E),
      onSecondaryContainer: Color(0xFFD3E6DB),
      tertiary: Color(0xFFE9B65A),
      tertiaryContainer: Color(0xFF5C4000),
      onTertiaryContainer: Color(0xFFFFDFA6),
      background: Color(0xFF1E1712),
      card: Color(0xFF2A211A),
      cardHigh: Color(0xFF352A21),
      text: Color(0xFFF3E9DD),
      muted: Color(0xFFBFAE9E),
      line: Color(0xFF3D3128),
      error: Color(0xFFFF9C85),
      cork: Color(0xFF3A2E25),
    ),
  ),
  // "Nile": calm river blues and teal with old gold. Nile Night is the evening version.
  AppStyle.nile: StyleSpec(
    heading: 'Amiri',
    headingWeight: FontWeight.w700,
    body: 'ReadexPro',
    note: 'Amiri',
    corner: 16,
    light: Palette(
      primary: Color(0xFF1C7C72),
      onPrimary: Color(0xFFFFFFFF),
      primaryContainer: Color(0xFFC6EAE5),
      onPrimaryContainer: Color(0xFF00201C),
      secondary: Color(0xFF3563C9),
      onSecondary: Color(0xFFFFFFFF),
      secondaryContainer: Color(0xFFDCE4FA),
      onSecondaryContainer: Color(0xFF0E2A66),
      tertiary: Color(0xFF8A5F08),
      tertiaryContainer: Color(0xFFF5DFAE),
      onTertiaryContainer: Color(0xFF2C1C00),
      background: Color(0xFFEEF5F5),
      card: Color(0xFFFFFFFF),
      cardHigh: Color(0xFFDCEDEC),
      text: Color(0xFF0C1D2A),
      muted: Color(0xFF4E6673),
      line: Color(0xFFD3E2E4),
      error: Color(0xFFB3261E),
      cork: Color(0xFFD5E6E6),
    ),
    dark: Palette(
      primary: Color(0xFF3BB3A6),
      onPrimary: Color(0xFF0C1D2A),
      primaryContainer: Color(0xFF1F5F58),
      onPrimaryContainer: Color(0xFFC9F2EC),
      secondary: Color(0xFF5C8DF6),
      onSecondary: Color(0xFF0C1D2A),
      secondaryContainer: Color(0xFF24406E),
      onSecondaryContainer: Color(0xFFD9E4FF),
      tertiary: Color(0xFFE8B44C),
      tertiaryContainer: Color(0xFF5A4310),
      onTertiaryContainer: Color(0xFFFFE3A8),
      background: Color(0xFF0C1D2A),
      card: Color(0xFF132B3B),
      cardHigh: Color(0xFF1B3A4E),
      text: Color(0xFFEAF2F3),
      muted: Color(0xFF9DB3BD),
      line: Color(0xFF22445A),
      error: Color(0xFFFF8A7A),
      cork: Color(0xFF1B3A4E),
    ),
  ),
  // "Circle": playful and bright, coral, sky and sun for every age. Plum-black at night.
  AppStyle.circle: StyleSpec(
    heading: 'Lemonada',
    headingWeight: FontWeight.w600,
    body: 'BalooBhaijaan2',
    note: 'BalooBhaijaan2',
    corner: 26,
    light: Palette(
      primary: Color(0xFFFF6B57),
      onPrimary: Color(0xFF1F1D2B),
      primaryContainer: Color(0xFFFFDAD3),
      onPrimaryContainer: Color(0xFF410A02),
      secondary: Color(0xFF2F80ED),
      onSecondary: Color(0xFFFFFFFF),
      secondaryContainer: Color(0xFFD6E6FF),
      onSecondaryContainer: Color(0xFF0B2D66),
      tertiary: Color(0xFF7A5A00),
      tertiaryContainer: Color(0xFFFFC83D),
      onTertiaryContainer: Color(0xFF2A1E00),
      background: Color(0xFFFFF7EF),
      card: Color(0xFFFFFFFF),
      cardHigh: Color(0xFFFFEBDD),
      text: Color(0xFF1F1D2B),
      muted: Color(0xFF5F5C72),
      line: Color(0xFFF1E4D8),
      error: Color(0xFFC2361F),
      cork: Color(0xFFFFE6D3),
    ),
    dark: Palette(
      primary: Color(0xFFFF7A66),
      onPrimary: Color(0xFF17161F),
      primaryContainer: Color(0xFF6A2A20),
      onPrimaryContainer: Color(0xFFFFDAD3),
      secondary: Color(0xFF5B9BFF),
      onSecondary: Color(0xFF17161F),
      secondaryContainer: Color(0xFF22344F),
      onSecondaryContainer: Color(0xFFD6E6FF),
      tertiary: Color(0xFFFFD25C),
      tertiaryContainer: Color(0xFF4A3D16),
      onTertiaryContainer: Color(0xFFFFE9A8),
      background: Color(0xFF17161F),
      card: Color(0xFF23212E),
      cardHigh: Color(0xFF2E2B3C),
      text: Color(0xFFF5F3FA),
      muted: Color(0xFFB4B0C6),
      line: Color(0xFF34314A),
      error: Color(0xFFFF8A7A),
      cork: Color(0xFF2E2B3C),
    ),
  ),
  // "Ink": quiet and editorial, black and white with one green. The dark version is its inverse.
  AppStyle.ink: StyleSpec(
    heading: 'ReemKufi',
    headingWeight: FontWeight.w600,
    body: 'PlexArabic',
    note: 'PlexArabic',
    small: 'PlexMono',
    corner: 10,
    light: Palette(
      primary: Color(0xFF1E6B4F),
      onPrimary: Color(0xFFFFFFFF),
      primaryContainer: Color(0xFFC9E4D6),
      onPrimaryContainer: Color(0xFF0A2A1E),
      secondary: Color(0xFF1E6B4F),
      onSecondary: Color(0xFFFFFFFF),
      secondaryContainer: Color(0xFFF0EFEA),
      onSecondaryContainer: Color(0xFF121212),
      tertiary: Color(0xFF5B4BA8),
      tertiaryContainer: Color(0xFFE4DFF7),
      onTertiaryContainer: Color(0xFF1D1046),
      background: Color(0xFFFAFAF7),
      card: Color(0xFFFFFFFF),
      cardHigh: Color(0xFFF0EFEA),
      text: Color(0xFF121212),
      muted: Color(0xFF62625E),
      line: Color(0xFFE6E4DE),
      error: Color(0xFFB3261E),
      cork: Color(0xFFF0EFEA),
    ),
    dark: Palette(
      primary: Color(0xFF4FBF8F),
      onPrimary: Color(0xFF0E1411),
      primaryContainer: Color(0xFF1F4A39),
      onPrimaryContainer: Color(0xFFC9F0DD),
      secondary: Color(0xFF4FBF8F),
      onSecondary: Color(0xFF0E1411),
      secondaryContainer: Color(0xFF262626),
      onSecondaryContainer: Color(0xFFEDEDE8),
      tertiary: Color(0xFFB3A7F0),
      tertiaryContainer: Color(0xFF3A3166),
      onTertiaryContainer: Color(0xFFE4DFF7),
      background: Color(0xFF111111),
      card: Color(0xFF1A1A1A),
      cardHigh: Color(0xFF232323),
      text: Color(0xFFEDEDE8),
      muted: Color(0xFFA3A39D),
      line: Color(0xFF2C2C2A),
      error: Color(0xFFFF8A80),
      cork: Color(0xFF232323),
    ),
  ),
};

/// The parts of a style that ThemeData has no slot for. Read with `StyleExtras.of(context)`.
class StyleExtras extends ThemeExtension<StyleExtras> {
  const StyleExtras({
    required this.noteFont,
    required this.headingFont,
    required this.corner,
    required this.cork,
    this.style = AppStyle.bayt,
  });

  /// Which style is on: each one lays out the board in its own way.
  final AppStyle style;
  final String noteFont, headingFont;
  final double corner;
  final Color cork;

  static StyleExtras of(BuildContext context) =>
      Theme.of(context).extension<StyleExtras>() ??
      const StyleExtras(noteFont: 'ArefRuqaa', headingFont: 'Lalezar', corner: 20, cork: Color(0xFFE9DCCB));

  @override
  StyleExtras copyWith({String? noteFont, String? headingFont, double? corner, Color? cork, AppStyle? style}) =>
      StyleExtras(
        style: style ?? this.style,
        noteFont: noteFont ?? this.noteFont,
        headingFont: headingFont ?? this.headingFont,
        corner: corner ?? this.corner,
        cork: cork ?? this.cork,
      );

  @override
  StyleExtras lerp(StyleExtras? other, double t) => t < 0.5 || other == null ? this : other;
}

/// Variable fonts (Readex Pro, Lemonada, Baloo Bhaijaan 2, Reem Kufi) need their weight set as a variation too.
TextStyle? _font(TextStyle? s, String family, {FontWeight? weight}) {
  if (s == null) return null;
  final w = weight ?? s.fontWeight ?? FontWeight.w400;
  return s.copyWith(fontFamily: family, fontWeight: w, fontVariations: [FontVariation('wght', w.value.toDouble())]);
}

ThemeData buildTheme(AppStyle style, Brightness brightness) {
  final spec = styles[style]!;
  final dark = brightness == Brightness.dark;
  final p = dark ? spec.dark : spec.light;
  final scheme = ColorScheme.fromSeed(seedColor: spec.light.primary, brightness: brightness).copyWith(
    primary: p.primary,
    onPrimary: p.onPrimary,
    primaryContainer: p.primaryContainer,
    onPrimaryContainer: p.onPrimaryContainer,
    secondary: p.secondary,
    onSecondary: p.onSecondary,
    secondaryContainer: p.secondaryContainer,
    onSecondaryContainer: p.onSecondaryContainer,
    tertiary: p.tertiary,
    tertiaryContainer: p.tertiaryContainer,
    onTertiaryContainer: p.onTertiaryContainer,
    surface: p.background,
    onSurface: p.text,
    onSurfaceVariant: p.muted,
    surfaceContainerLowest: p.card,
    surfaceContainerLow: p.card,
    surfaceContainer: p.card,
    surfaceContainerHigh: p.cardHigh,
    surfaceContainerHighest: p.cardHigh,
    outlineVariant: p.line,
    error: p.error,
  );
  final base = ThemeData(useMaterial3: true, colorScheme: scheme, fontFamily: spec.body);
  final t = base.textTheme;
  TextStyle? h(TextStyle? s) => _font(s, spec.heading, weight: spec.headingWeight);
  TextStyle? b(TextStyle? s) => _font(s, spec.body);
  final r = BorderRadius.circular(spec.corner);
  return base.copyWith(
    scaffoldBackgroundColor: scheme.surface,
    extensions: [
      StyleExtras(style: style, noteFont: spec.note, headingFont: spec.heading, corner: spec.corner, cork: p.cork),
    ],
    textTheme: t.copyWith(
      displayLarge: h(t.displayLarge),
      displayMedium: h(t.displayMedium),
      displaySmall: h(t.displaySmall),
      headlineLarge: h(t.headlineLarge),
      headlineMedium: h(t.headlineMedium),
      headlineSmall: h(t.headlineSmall),
      titleLarge: h(t.titleLarge)?.copyWith(fontSize: 24),
      titleMedium: b(t.titleMedium),
      titleSmall: b(t.titleSmall),
      bodyLarge: b(t.bodyLarge),
      bodyMedium: b(t.bodyMedium),
      bodySmall: b(t.bodySmall),
      labelLarge: b(t.labelLarge),
      labelMedium: b(t.labelMedium),
      labelSmall: spec.small == null ? b(t.labelSmall) : _font(t.labelSmall, spec.small!),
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
      titleTextStyle: h(t.titleLarge)?.copyWith(fontSize: 26, color: scheme.onSurface),
    ),
    cardTheme: CardThemeData(
      color: scheme.surfaceContainerLow,
      elevation: 0,
      margin: const EdgeInsets.symmetric(horizontal: 12, vertical: 4),
      shape: RoundedRectangleBorder(borderRadius: r),
    ),
    // Soft rounded fields filled with the card colour, like La Familia's login.
    inputDecorationTheme: InputDecorationTheme(
      filled: true,
      fillColor: scheme.surfaceContainerLow,
      border: OutlineInputBorder(borderRadius: r),
      enabledBorder: OutlineInputBorder(
        borderRadius: r,
        borderSide: BorderSide(color: scheme.outlineVariant),
      ),
      focusedBorder: OutlineInputBorder(
        borderRadius: r,
        borderSide: BorderSide(color: scheme.primary, width: 2),
      ),
    ),
    filledButtonTheme: FilledButtonThemeData(
      style: FilledButton.styleFrom(
        // Tall but not forced full width (a full-width minimum breaks buttons inside a Row).
        minimumSize: const Size(64, 56),
        shape: RoundedRectangleBorder(borderRadius: r),
        textStyle: _font(const TextStyle(fontSize: 16), spec.body, weight: FontWeight.w500),
      ),
    ),
    floatingActionButtonTheme: FloatingActionButtonThemeData(
      backgroundColor: scheme.primary,
      foregroundColor: scheme.onPrimary,
      shape: RoundedRectangleBorder(borderRadius: r),
    ),
  );
}

final ThemeData lightTheme = buildTheme(AppStyle.bayt, Brightness.light);
final ThemeData darkTheme = buildTheme(AppStyle.bayt, Brightness.dark);
