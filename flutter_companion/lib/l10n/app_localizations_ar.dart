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

  @override
  String get welcomeBack => 'أهلًا بعودتك';

  @override
  String get boardTitle => 'لوحة العائلة';

  @override
  String get boardTagline => 'ملاحظات وقوائم وخطط للبيت';

  @override
  String get orDivider => 'أو';

  @override
  String get continueGoogle => 'المتابعة بحساب Google';

  @override
  String get continuePhone => 'المتابعة برقم الهاتف';

  @override
  String get newHere => 'جديد هنا؟';

  @override
  String get createAccountLink => 'أنشئ حسابًا';

  @override
  String get showPassword => 'إظهار';

  @override
  String get hidePassword => 'إخفاء';

  @override
  String get joinTitle => 'انضم إلى اللوحة';

  @override
  String get joinSub => 'حساب واحد لـ La Familia\nولوحة العائلة';

  @override
  String get createAccount => 'إنشاء حساب';

  @override
  String get yourName => 'اسمك';

  @override
  String get passwordRule =>
      '6 أحرف على الأقل. سنرسل إليك رابطًا لتوثيق بريدك.';

  @override
  String get haveAccount => 'لديك حساب بالفعل؟';

  @override
  String get phoneTitle => 'رقم هاتفك';

  @override
  String get phoneSubtitle =>
      'سنرسل رمزًا من 6 أرقام برسالة SMS للتأكد أنه أنت.';

  @override
  String get phoneNumber => 'رقم الهاتف';

  @override
  String get sendCode => 'إرسال الرمز';

  @override
  String get phoneHintNumber => 'اختر دولتك ثم اكتب الرقم بدون الصفر الأول.';

  @override
  String get codeTitle => 'أدخل الرمز';

  @override
  String sentTo(String number) {
    return 'أُرسل إلى $number';
  }

  @override
  String get wrongNumber => 'رقم خاطئ؟';

  @override
  String resendIn(String time) {
    return 'إعادة الإرسال بعد $time';
  }

  @override
  String get resendCode => 'إعادة إرسال الرمز';

  @override
  String get verify => 'تأكيد';

  @override
  String get codeHint => 'عند وصول الرسالة، يُكتب الرمز تلقائيًا.';

  @override
  String get lastStepTitle => 'خطوة أخيرة';

  @override
  String get lastStepSub => 'هكذا ستراك عائلتك على اللوحة.';

  @override
  String get addPhoto => 'أضف صورة (اختياري)';

  @override
  String get status => 'الحالة';

  @override
  String get continueButton => 'متابعة';

  @override
  String signedInWith(String number) {
    return 'تم تسجيل الدخول بـ $number';
  }

  @override
  String get back => 'رجوع';

  @override
  String get errName => 'من فضلك اكتب اسمك.';

  @override
  String get errBadEmail => 'أدخل بريدًا إلكترونيًا صحيحًا.';

  @override
  String get errWeakPassword => 'يجب أن تكون كلمة المرور 6 أحرف على الأقل.';

  @override
  String get errEmailInUse =>
      'هذا البريد له حساب بالفعل. سجّل الدخول بدلًا من ذلك.';

  @override
  String get errGoogleNotSetUp =>
      'الدخول بحساب Google غير مُعدّ لهذا التطبيق بعد.';

  @override
  String get errGoogleFailed => 'لم ينجح الدخول بحساب Google. حاول مرة أخرى.';

  @override
  String get errInvalidNumber =>
      'تحقّق من الرقم: اختر الدولة ثم اكتبه بدون الصفر الأول.';

  @override
  String get errNotAllowed =>
      'الدخول برسائل SMS غير متاح لهذا الرقم بعد. استخدم Google أو البريد الآن.';

  @override
  String get errTooMany => 'محاولات كثيرة. انتظر قليلًا ثم حاول مرة أخرى.';

  @override
  String get errWrongCode => 'الرمز غير صحيح. تحقّق من الرسالة وحاول مرة أخرى.';

  @override
  String get errCodeExpired => 'انتهت صلاحية الرمز. اضغط إعادة إرسال الرمز.';

  @override
  String get errNetwork => 'لا يوجد اتصال بالإنترنت. تحقّق منه وحاول مرة أخرى.';

  @override
  String get errFailed => 'حدث خطأ ما. حاول مرة أخرى.';
}
