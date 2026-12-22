import 'package:flutter_test/flutter_test.dart';
import 'package:la_familia_flutter/data/chat_models.dart';
import 'package:la_familia_flutter/l10n/app_localizations.dart';
import 'package:la_familia_flutter/screens/conversations_screen.dart';
import 'package:la_familia_flutter/screens/login_screen.dart';
import 'package:la_familia_flutter/theme.dart';
import 'package:material_ui/material_ui.dart';

import 'widget_test.dart' show FakeChatSource;

Widget app(Widget home, {required Locale locale, ThemeData? theme}) => MaterialApp(
  locale: locale,
  theme: theme ?? lightTheme,
  localizationsDelegates: [
    AppLocalizations.delegate,
    ...GlobalMaterialLocalizations.delegates, // Material, Cupertino and widgets texts (from material_ui)
  ],
  supportedLocales: AppLocalizations.supportedLocales,
  home: home,
);

void main() {
  testWidgets('Arabic: texts are translated and the layout is right-to-left', (tester) async {
    await tester.pumpWidget(app(const LoginScreen(), locale: const Locale('ar')));
    expect(find.text('تسجيل الدخول'), findsOneWidget);
    final direction = Directionality.of(tester.element(find.byType(LoginScreen)));
    expect(direction, TextDirection.rtl);
  });

  testWidgets('English: left-to-right', (tester) async {
    await tester.pumpWidget(app(const LoginScreen(), locale: const Locale('en')));
    expect(find.text('Sign in'), findsOneWidget);
    expect(Directionality.of(tester.element(find.byType(LoginScreen))), TextDirection.ltr);
  });

  testWidgets('Arabic conversation list title', (tester) async {
    final source = FakeChatSource(const [
      ConversationSummary(id: 'c1', title: 'Mona', lastMessageText: 'hi', lastMessageAt: 1),
    ]);
    await tester.pumpWidget(
      app(
        ConversationsScreen(userId: 'me', source: source, onSignOut: () {}),
        locale: const Locale('ar'),
      ),
    );
    await tester.pump();
    expect(find.text('المحادثات'), findsOneWidget);
  });

  test('theme uses the La Familia primary colours', () {
    expect(lightTheme.colorScheme.primary, styles[AppStyle.bayt]!.light.primary);
    expect(darkTheme.colorScheme.primary, styles[AppStyle.bayt]!.dark.primary);
    expect(darkTheme.colorScheme.brightness, Brightness.dark);
  });
}
