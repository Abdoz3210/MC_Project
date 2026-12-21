// ignore: unused_import
import 'package:intl/intl.dart' as intl;

import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for Arabic (`ar`).
class AppLocalizationsAr extends AppLocalizations {
  AppLocalizationsAr([String locale = 'ar']) : super(locale);

  @override
  String get appTitle => 'لا فاميليا';

  @override
  String get email => 'البريد الإلكتروني';

  @override
  String get password => 'كلمة المرور';

  @override
  String get signIn => 'تسجيل الدخول';

  @override
  String get emptyFields => 'يرجى إدخال البريد الإلكتروني وكلمة المرور.';

  @override
  String get signInFailed =>
      'فشل تسجيل الدخول. تحقق من البريد الإلكتروني وكلمة المرور.';

  @override
  String get conversations => 'المحادثات';

  @override
  String get signOut => 'تسجيل الخروج';

  @override
  String get noConversations => 'لا توجد محادثات بعد.';

  @override
  String get loadFailed => 'تعذّر تحميل المحادثات.';

  @override
  String get noMessages => 'لا توجد رسائل بعد.';
}
