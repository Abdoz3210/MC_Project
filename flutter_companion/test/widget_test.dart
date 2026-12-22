import 'dart:async';

import 'package:flutter_test/flutter_test.dart';
import 'package:la_familia_flutter/data/chat_models.dart';
import 'package:la_familia_flutter/data/chat_source.dart';
import 'package:la_familia_flutter/l10n/app_localizations.dart';
import 'package:la_familia_flutter/screens/conversations_screen.dart';
import 'package:la_familia_flutter/screens/login_screen.dart';
import 'package:material_ui/material_ui.dart';

/// A fake data source: no Firebase needed in tests.
class FakeChatSource implements ChatSource {
  FakeChatSource(this.list);
  final List<ConversationSummary> list;

  @override
  Stream<List<ConversationSummary>> conversations(String userId) => Stream.value(list);

  @override
  Stream<List<ChatMessage>> messages(String conversationId) => Stream.value(const [
        ChatMessage(id: 'n1', senderId: 'me', body: 'Abdo added Mona', createdAt: 0, isNotice: true),
        ChatMessage(id: 'm1', senderId: 'other', body: 'Hi there', createdAt: 1),
      ]);
}

/// The app's MaterialApp setup (theme + translations) around one screen.
Widget app(Widget home, {Locale locale = const Locale('en')}) => MaterialApp(
      locale: locale,
      localizationsDelegates: [
        AppLocalizations.delegate,
        ...GlobalMaterialLocalizations.delegates, // Material, Cupertino and widgets texts (from material_ui)
      ],
      supportedLocales: AppLocalizations.supportedLocales,
      home: home,
    );

void main() {
  testWidgets('login shows email, password and a sign-in button', (tester) async {
    await tester.pumpWidget(app(const LoginScreen()));
    expect(find.byKey(const Key('email')), findsOneWidget);
    expect(find.byKey(const Key('password')), findsOneWidget);
    expect(find.text('Sign in'), findsOneWidget);
  });

  testWidgets('empty form shows an error and does not sign in', (tester) async {
    var called = false;
    await tester.pumpWidget(app(LoginScreen(onSignIn: (_, _) async => called = true)));
    await tester.tap(find.text('Sign in'));
    await tester.pump();
    expect(find.text('Please enter your email and password.'), findsOneWidget);
    expect(called, isFalse);
  });

  testWidgets('filled form calls sign-in with the trimmed email', (tester) async {
    String? email;
    await tester.pumpWidget(app(LoginScreen(onSignIn: (e, _) async => email = e)));
    await tester.enterText(find.byKey(const Key('email')), '  mona@example.com ');
    await tester.enterText(find.byKey(const Key('password')), 'secret1');
    await tester.tap(find.text('Sign in'));
    await tester.pump();
    expect(email, 'mona@example.com');
  });

  testWidgets('conversation list shows titles and opens a chat', (tester) async {
    final source = FakeChatSource(const [
      ConversationSummary(id: 'c1', title: 'Mona', lastMessageText: 'See you', lastMessageAt: 2),
      ConversationSummary(id: 'c2', title: 'Karim', lastMessageText: 'ok', lastMessageAt: 1),
    ]);
    await tester.pumpWidget(app(ConversationsScreen(userId: 'me', source: source, onSignOut: () {})));
    await tester.pump();
    expect(find.text('Mona'), findsOneWidget);
    expect(find.text('Karim'), findsOneWidget);

    await tester.tap(find.text('Mona'));
    await tester.pumpAndSettle();
    expect(find.text('Hi there'), findsOneWidget);
  });

  testWidgets('a group shows its name, a group icon and who wrote each message', (tester) async {
    final source = FakeChatSource(const [
      ConversationSummary(
        id: 'g1',
        title: 'Family',
        lastMessageText: 'Hi there',
        lastMessageAt: 3,
        isGroup: true,
        memberNames: {'me': 'Abdo', 'other': 'Mona'},
      ),
    ]);
    await tester.pumpWidget(app(ConversationsScreen(userId: 'me', source: source, onSignOut: () {})));
    await tester.pump();
    expect(find.text('Family'), findsOneWidget);
    expect(find.byIcon(Icons.group), findsOneWidget);

    await tester.tap(find.text('Family'));
    await tester.pumpAndSettle();
    expect(find.text('Mona'), findsOneWidget); // sender name above "Hi there"
    expect(find.text('Hi there'), findsWidgets);
    // A notice is one centered line, with no sender name.
    expect(find.text('Abdo added Mona'), findsOneWidget);
    expect(find.ancestor(of: find.text('Abdo added Mona'), matching: find.byType(Center)), findsWidgets);
  });

  testWidgets('empty list shows a friendly message', (tester) async {
    await tester.pumpWidget(app(ConversationsScreen(userId: 'me', source: FakeChatSource(const []), onSignOut: () {})));
    await tester.pump();
    expect(find.text('No conversations yet.'), findsOneWidget);
  });
}
