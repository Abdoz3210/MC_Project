import 'package:flutter_test/flutter_test.dart';
import 'package:la_familia_flutter/l10n/app_localizations.dart';
import 'package:la_familia_flutter/screens/login_screen.dart';
import 'package:la_familia_flutter/screens/register_screen.dart';
import 'package:la_familia_flutter/theme.dart';
import 'package:material_ui/material_ui.dart';

Widget styled(Widget home, AppStyle style) => MaterialApp(
      theme: buildTheme(style, Brightness.light),
      localizationsDelegates: [AppLocalizations.delegate, ...GlobalMaterialLocalizations.delegates],
      supportedLocales: AppLocalizations.supportedLocales,
      home: home,
    );

void main() {
  for (final style in AppStyle.values) {
    testWidgets('${style.name}: log in offers Google, phone and creating an account', (tester) async {
      tester.view.physicalSize = const Size(1080, 2400);
      tester.view.devicePixelRatio = 2.75;
      addTearDown(tester.view.reset);
      await tester.pumpWidget(styled(const LoginScreen(), style));
      final ink = style == AppStyle.ink;
      String c(String s) => ink ? s.toUpperCase() : s;
      expect(find.text(c('Continue with Google')), findsOneWidget);
      expect(find.text(c('Continue with phone number')), findsOneWidget);
      expect(find.text(c('Create an account')), findsOneWidget);
      expect(tester.takeException(), isNull);
    });
  }

  testWidgets('create account asks for a name first', (tester) async {
    tester.view.physicalSize = const Size(1080, 2400);
    tester.view.devicePixelRatio = 2.75;
    addTearDown(tester.view.reset);
    await tester.pumpWidget(styled(const RegisterScreen(), AppStyle.bayt));
    await tester.tap(find.widgetWithText(FilledButton, 'Create account'));
    await tester.pump();
    expect(find.text('Please write your name.'), findsOneWidget);
  });

  testWidgets('create account checks the password length before calling Firebase', (tester) async {
    tester.view.physicalSize = const Size(1080, 2400);
    tester.view.devicePixelRatio = 2.75;
    addTearDown(tester.view.reset);
    await tester.pumpWidget(styled(const RegisterScreen(), AppStyle.nile));
    await tester.enterText(find.byKey(const Key('name')), 'Mona');
    await tester.enterText(find.byKey(const Key('newEmail')), 'mona@example.com');
    await tester.enterText(find.byKey(const Key('newPassword')), '123');
    await tester.tap(find.widgetWithText(FilledButton, 'Create account'));
    await tester.pump();
    expect(find.text('The password needs at least 6 characters.'), findsOneWidget);
  });

  testWidgets('log in screen opens create account', (tester) async {
    tester.view.physicalSize = const Size(1080, 2400);
    tester.view.devicePixelRatio = 2.75;
    addTearDown(tester.view.reset);
    await tester.pumpWidget(styled(const LoginScreen(), AppStyle.circle));
    await tester.tap(find.text('Create an account'));
    await tester.pumpAndSettle();
    expect(find.text('Join the board'), findsOneWidget);
  });
}
