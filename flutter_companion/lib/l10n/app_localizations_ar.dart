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

  @override
  String get board => 'اللوحة';

  @override
  String get notes => 'ملاحظات';

  @override
  String get shopping => 'المشتريات';

  @override
  String get events => 'المواعيد';

  @override
  String get addItem => 'أضف إلى اللوحة';

  @override
  String get itemText => 'ماذا يجب أن تعرف العائلة؟';

  @override
  String get itemEmpty => 'اكتب شيئاً أولاً.';

  @override
  String get shareWith => 'مشاركة مع';

  @override
  String get pickDate => 'اختر يوماً';

  @override
  String get save => 'حفظ';

  @override
  String get cancel => 'إلغاء';

  @override
  String get delete => 'حذف';

  @override
  String get emptyNotes => 'لا توجد ملاحظات بعد.';

  @override
  String get emptyShopping => 'قائمة المشتريات فارغة.';

  @override
  String get emptyEvents => 'لا توجد مواعيد قادمة.';

  @override
  String get boardLoadFailed => 'تعذّر تحميل اللوحة.';

  @override
  String get needChat => 'ابدأ محادثة في لا فاميليا أولاً، ثم شارك معها.';

  @override
  String get itemSaved => 'أُضيف إلى اللوحة';

  @override
  String get addedByYou => 'أضفتها أنت';

  @override
  String addedBy(String name) {
    return 'أضافها $name';
  }

  @override
  String toBuy(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: 'بقي $count عنصراً للشراء',
      few: 'بقيت $count عناصر للشراء',
      two: 'بقي عنصران للشراء',
      one: 'بقي عنصر واحد للشراء',
      zero: 'تم شراء كل شيء',
    );
    return '$_temp0';
  }

  @override
  String get changeStyle => 'تغيير النمط';

  @override
  String get style => 'النمط';

  @override
  String get styleBayt => 'بيت';

  @override
  String get styleBaytLine => 'مطبخ العائلة الدافئ';

  @override
  String get styleNile => 'النيل';

  @override
  String get styleNileLine => 'أزرق هادئ كالنهر، مناسب للمساء';

  @override
  String get styleCircle => 'دائرة';

  @override
  String get styleCircleLine => 'ألوان مشرقة ومرحة لكل الأعمار';

  @override
  String get styleInk => 'حبر';

  @override
  String get styleInkLine => 'أبيض وأسود هادئ مع لون أخضر واحد';

  @override
  String get modeSystem => 'الهاتف';

  @override
  String get modeLight => 'فاتح';

  @override
  String get modeDark => 'داكن';

  @override
  String get filterAll => 'الكل';

  @override
  String get today => 'اليوم';

  @override
  String get tomorrow => 'غداً';

  @override
  String get noDate => 'بدون موعد';

  @override
  String boughtOf(int done, int total) {
    return 'تم شراء $done من $total';
  }

  @override
  String get emptyBoard =>
      'لا يوجد شيء على اللوحة بعد. أضف ملاحظة أو شيئاً للشراء أو موعداً.';

  @override
  String get you => 'أنت';
}
