import 'package:material_ui/material_ui.dart';

/// The same colours as the Android app (app/src/main/java/.../ui/theme/Color.kt),
/// so both apps look like one product.
class FamilyColors {
  static const primaryLight = Color(0xFFB4492F);
  static const onPrimaryLight = Color(0xFFFFFFFF);
  static const primaryContainerLight = Color(0xFFFFDBD1);
  static const onPrimaryContainerLight = Color(0xFF3B0A00);
  static const secondaryLight = Color(0xFF00696B);
  static const tertiaryLight = Color(0xFF7A5900);
  static const backgroundLight = Color(0xFFFFF8F6);
  static const surfaceVariantLight = Color(0xFFF5DED8);

  static const primaryDark = Color(0xFFFFB4A1);
  static const onPrimaryDark = Color(0xFF601600);
  static const primaryContainerDark = Color(0xFF8C3019);
  static const onPrimaryContainerDark = Color(0xFFFFDBD1);
  static const secondaryDark = Color(0xFF4CDADC);
  static const tertiaryDark = Color(0xFFF2BF48);
  static const backgroundDark = Color(0xFF1A110F);
  static const surfaceVariantDark = Color(0xFF53433F);
}

ThemeData _build(Brightness brightness) {
  final dark = brightness == Brightness.dark;
  final scheme = ColorScheme.fromSeed(seedColor: FamilyColors.primaryLight, brightness: brightness).copyWith(
    primary: dark ? FamilyColors.primaryDark : FamilyColors.primaryLight,
    onPrimary: dark ? FamilyColors.onPrimaryDark : FamilyColors.onPrimaryLight,
    primaryContainer: dark ? FamilyColors.primaryContainerDark : FamilyColors.primaryContainerLight,
    onPrimaryContainer: dark ? FamilyColors.onPrimaryContainerDark : FamilyColors.onPrimaryContainerLight,
    secondary: dark ? FamilyColors.secondaryDark : FamilyColors.secondaryLight,
    tertiary: dark ? FamilyColors.tertiaryDark : FamilyColors.tertiaryLight,
    surface: dark ? FamilyColors.backgroundDark : FamilyColors.backgroundLight,
    surfaceContainerHighest: dark ? FamilyColors.surfaceVariantDark : FamilyColors.surfaceVariantLight,
  );
  return ThemeData(useMaterial3: true, colorScheme: scheme);
}

final ThemeData lightTheme = _build(Brightness.light);
final ThemeData darkTheme = _build(Brightness.dark);
