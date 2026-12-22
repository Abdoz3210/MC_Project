import 'package:flutter_test/flutter_test.dart';
import 'package:la_familia_flutter/data/style_settings.dart';
import 'package:la_familia_flutter/l10n/app_localizations.dart';
import 'package:la_familia_flutter/theme.dart';
import 'package:la_familia_flutter/widgets/style_sheet.dart';
import 'package:material_ui/material_ui.dart';
import 'package:shared_preferences/shared_preferences.dart';

void main() {
  test('saved style and mode are restored; unknown values give the defaults', () async {
    SharedPreferences.setMockInitialValues({'style': 'nile', 'theme_mode': 'dark'});
    final saved = await StyleSettings.load();
    expect(saved.style, AppStyle.nile);
    expect(saved.mode, ThemeMode.dark);

    SharedPreferences.setMockInitialValues({'style': 'neon'});
    final fallback = await StyleSettings.load();
    expect(fallback.style, AppStyle.bayt);
    expect(fallback.mode, ThemeMode.system);
  });

  test('every style builds a light and a dark theme with its own colours', () {
    for (final style in AppStyle.values) {
      final light = buildTheme(style, Brightness.light);
      final dark = buildTheme(style, Brightness.dark);
      expect(light.colorScheme.primary, styles[style]!.light.primary);
      expect(dark.colorScheme.primary, styles[style]!.dark.primary);
      expect(dark.brightness, Brightness.dark);
      expect(light.extension<StyleExtras>()!.noteFont, styles[style]!.note);
    }
  });

  testWidgets('picking a style in the sheet changes and saves it', (tester) async {
    SharedPreferences.setMockInitialValues({});
    final settings = await StyleSettings.load();
    await tester.pumpWidget(
      MaterialApp(
        theme: buildTheme(AppStyle.bayt, Brightness.light),
        localizationsDelegates: AppLocalizations.localizationsDelegates,
        supportedLocales: AppLocalizations.supportedLocales,
        home: Builder(
          builder: (context) => Scaffold(
            body: Center(
              child: TextButton(onPressed: () => showStyleSheet(context, settings), child: const Text('open')),
            ),
          ),
        ),
      ),
    );
    await tester.tap(find.text('open'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Ink'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Dark'));
    await tester.pumpAndSettle();

    expect(settings.style, AppStyle.ink);
    expect(settings.mode, ThemeMode.dark);
    final prefs = await SharedPreferences.getInstance();
    expect(prefs.getString('style'), 'ink');
    expect(prefs.getString('theme_mode'), 'dark');
  });
}
