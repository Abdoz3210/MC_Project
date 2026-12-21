// ignore: unused_import
import 'package:intl/intl.dart' as intl;

import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for English (`en`).
class AppLocalizationsEn extends AppLocalizations {
  AppLocalizationsEn([String locale = 'en']) : super(locale);

  @override
  String get appTitle => 'La Familia';

  @override
  String get email => 'Email';

  @override
  String get password => 'Password';

  @override
  String get signIn => 'Sign in';

  @override
  String get emptyFields => 'Please enter your email and password.';

  @override
  String get signInFailed => 'Sign-in failed. Check your email and password.';

  @override
  String get conversations => 'Conversations';

  @override
  String get signOut => 'Sign out';

  @override
  String get noConversations => 'No conversations yet.';

  @override
  String get loadFailed => 'Could not load conversations.';

  @override
  String get noMessages => 'No messages yet.';
}
