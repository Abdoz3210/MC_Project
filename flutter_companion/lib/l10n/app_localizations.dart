import 'dart:async';

import 'package:flutter/foundation.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:intl/intl.dart' as intl;

import 'app_localizations_ar.dart';
import 'app_localizations_en.dart';

// ignore_for_file: type=lint

/// Callers can lookup localized strings with an instance of AppLocalizations
/// returned by `AppLocalizations.of(context)`.
///
/// Applications need to include `AppLocalizations.delegate()` in their app's
/// `localizationDelegates` list, and the locales they support in the app's
/// `supportedLocales` list. For example:
///
/// ```dart
/// import 'l10n/app_localizations.dart';
///
/// return MaterialApp(
///   localizationsDelegates: AppLocalizations.localizationsDelegates,
///   supportedLocales: AppLocalizations.supportedLocales,
///   home: MyApplicationHome(),
/// );
/// ```
///
/// ## Update pubspec.yaml
///
/// Please make sure to update your pubspec.yaml to include the following
/// packages:
///
/// ```yaml
/// dependencies:
///   # Internationalization support.
///   flutter_localizations:
///     sdk: flutter
///   intl: any # Use the pinned version from flutter_localizations
///
///   # Rest of dependencies
/// ```
///
/// ## iOS Applications
///
/// iOS applications define key application metadata, including supported
/// locales, in an Info.plist file that is built into the application bundle.
/// To configure the locales supported by your app, you’ll need to edit this
/// file.
///
/// First, open your project’s ios/Runner.xcworkspace Xcode workspace file.
/// Then, in the Project Navigator, open the Info.plist file under the Runner
/// project’s Runner folder.
///
/// Next, select the Information Property List item, select Add Item from the
/// Editor menu, then select Localizations from the pop-up menu.
///
/// Select and expand the newly-created Localizations item then, for each
/// locale your application supports, add a new item and select the locale
/// you wish to add from the pop-up menu in the Value field. This list should
/// be consistent with the languages listed in the AppLocalizations.supportedLocales
/// property.
abstract class AppLocalizations {
  AppLocalizations(String locale)
    : localeName = intl.Intl.canonicalizedLocale(locale.toString());

  final String localeName;

  static AppLocalizations? of(BuildContext context) {
    return Localizations.of<AppLocalizations>(context, AppLocalizations);
  }

  static const LocalizationsDelegate<AppLocalizations> delegate =
      _AppLocalizationsDelegate();

  /// A list of this localizations delegate along with the default localizations
  /// delegates.
  ///
  /// Returns a list of localizations delegates containing this delegate along with
  /// GlobalMaterialLocalizations.delegate, GlobalCupertinoLocalizations.delegate,
  /// and GlobalWidgetsLocalizations.delegate.
  ///
  /// Additional delegates can be added by appending to this list in
  /// MaterialApp. This list does not have to be used at all if a custom list
  /// of delegates is preferred or required.
  static const List<LocalizationsDelegate<dynamic>> localizationsDelegates =
      <LocalizationsDelegate<dynamic>>[
        delegate,
        GlobalMaterialLocalizations.delegate,
        GlobalCupertinoLocalizations.delegate,
        GlobalWidgetsLocalizations.delegate,
      ];

  /// A list of this localizations delegate's supported locales.
  static const List<Locale> supportedLocales = <Locale>[
    Locale('ar'),
    Locale('en'),
  ];

  /// No description provided for @appTitle.
  ///
  /// In en, this message translates to:
  /// **'La Familia'**
  String get appTitle;

  /// No description provided for @email.
  ///
  /// In en, this message translates to:
  /// **'Email'**
  String get email;

  /// No description provided for @password.
  ///
  /// In en, this message translates to:
  /// **'Password'**
  String get password;

  /// No description provided for @signIn.
  ///
  /// In en, this message translates to:
  /// **'Sign in'**
  String get signIn;

  /// No description provided for @emptyFields.
  ///
  /// In en, this message translates to:
  /// **'Please enter your email and password.'**
  String get emptyFields;

  /// No description provided for @signInFailed.
  ///
  /// In en, this message translates to:
  /// **'Sign-in failed. Check your email and password.'**
  String get signInFailed;

  /// No description provided for @conversations.
  ///
  /// In en, this message translates to:
  /// **'Conversations'**
  String get conversations;

  /// No description provided for @signOut.
  ///
  /// In en, this message translates to:
  /// **'Sign out'**
  String get signOut;

  /// No description provided for @noConversations.
  ///
  /// In en, this message translates to:
  /// **'No conversations yet.'**
  String get noConversations;

  /// No description provided for @loadFailed.
  ///
  /// In en, this message translates to:
  /// **'Could not load conversations.'**
  String get loadFailed;

  /// No description provided for @noMessages.
  ///
  /// In en, this message translates to:
  /// **'No messages yet.'**
  String get noMessages;

  /// No description provided for @board.
  ///
  /// In en, this message translates to:
  /// **'Board'**
  String get board;

  /// No description provided for @notes.
  ///
  /// In en, this message translates to:
  /// **'Notes'**
  String get notes;

  /// No description provided for @shopping.
  ///
  /// In en, this message translates to:
  /// **'Shopping'**
  String get shopping;

  /// No description provided for @events.
  ///
  /// In en, this message translates to:
  /// **'Events'**
  String get events;

  /// No description provided for @addItem.
  ///
  /// In en, this message translates to:
  /// **'Add to board'**
  String get addItem;

  /// No description provided for @itemText.
  ///
  /// In en, this message translates to:
  /// **'What should the family know?'**
  String get itemText;

  /// No description provided for @itemEmpty.
  ///
  /// In en, this message translates to:
  /// **'Write something first.'**
  String get itemEmpty;

  /// No description provided for @shareWith.
  ///
  /// In en, this message translates to:
  /// **'Share with'**
  String get shareWith;

  /// No description provided for @pickDate.
  ///
  /// In en, this message translates to:
  /// **'Pick a day'**
  String get pickDate;

  /// No description provided for @save.
  ///
  /// In en, this message translates to:
  /// **'Save'**
  String get save;

  /// No description provided for @cancel.
  ///
  /// In en, this message translates to:
  /// **'Cancel'**
  String get cancel;

  /// No description provided for @delete.
  ///
  /// In en, this message translates to:
  /// **'Delete'**
  String get delete;

  /// No description provided for @emptyNotes.
  ///
  /// In en, this message translates to:
  /// **'No notes yet.'**
  String get emptyNotes;

  /// No description provided for @emptyShopping.
  ///
  /// In en, this message translates to:
  /// **'The shopping list is empty.'**
  String get emptyShopping;

  /// No description provided for @emptyEvents.
  ///
  /// In en, this message translates to:
  /// **'No upcoming events.'**
  String get emptyEvents;

  /// No description provided for @boardLoadFailed.
  ///
  /// In en, this message translates to:
  /// **'Could not load the board.'**
  String get boardLoadFailed;

  /// No description provided for @needChat.
  ///
  /// In en, this message translates to:
  /// **'Start a chat in La Familia first, then share with it.'**
  String get needChat;

  /// No description provided for @itemSaved.
  ///
  /// In en, this message translates to:
  /// **'Added to the board'**
  String get itemSaved;

  /// No description provided for @addedByYou.
  ///
  /// In en, this message translates to:
  /// **'by you'**
  String get addedByYou;

  /// No description provided for @addedBy.
  ///
  /// In en, this message translates to:
  /// **'by {name}'**
  String addedBy(String name);

  /// No description provided for @toBuy.
  ///
  /// In en, this message translates to:
  /// **'{count, plural, =0{Everything is bought} =1{1 item left to buy} other{{count} items left to buy}}'**
  String toBuy(int count);

  /// No description provided for @changeStyle.
  ///
  /// In en, this message translates to:
  /// **'Change style'**
  String get changeStyle;

  /// No description provided for @style.
  ///
  /// In en, this message translates to:
  /// **'Style'**
  String get style;

  /// No description provided for @styleBayt.
  ///
  /// In en, this message translates to:
  /// **'Bayt'**
  String get styleBayt;

  /// No description provided for @styleBaytLine.
  ///
  /// In en, this message translates to:
  /// **'The warm family kitchen'**
  String get styleBaytLine;

  /// No description provided for @styleNile.
  ///
  /// In en, this message translates to:
  /// **'Nile'**
  String get styleNile;

  /// No description provided for @styleNileLine.
  ///
  /// In en, this message translates to:
  /// **'Calm river blues, made for evenings'**
  String get styleNileLine;

  /// No description provided for @styleCircle.
  ///
  /// In en, this message translates to:
  /// **'Circle'**
  String get styleCircle;

  /// No description provided for @styleCircleLine.
  ///
  /// In en, this message translates to:
  /// **'Bright and playful, for every age'**
  String get styleCircleLine;

  /// No description provided for @styleInk.
  ///
  /// In en, this message translates to:
  /// **'Ink'**
  String get styleInk;

  /// No description provided for @styleInkLine.
  ///
  /// In en, this message translates to:
  /// **'Quiet black and white with one green'**
  String get styleInkLine;

  /// No description provided for @modeSystem.
  ///
  /// In en, this message translates to:
  /// **'Phone'**
  String get modeSystem;

  /// No description provided for @modeLight.
  ///
  /// In en, this message translates to:
  /// **'Light'**
  String get modeLight;

  /// No description provided for @modeDark.
  ///
  /// In en, this message translates to:
  /// **'Dark'**
  String get modeDark;

  /// No description provided for @filterAll.
  ///
  /// In en, this message translates to:
  /// **'All'**
  String get filterAll;

  /// No description provided for @today.
  ///
  /// In en, this message translates to:
  /// **'Today'**
  String get today;

  /// No description provided for @tomorrow.
  ///
  /// In en, this message translates to:
  /// **'Tomorrow'**
  String get tomorrow;

  /// No description provided for @noDate.
  ///
  /// In en, this message translates to:
  /// **'No date'**
  String get noDate;

  /// No description provided for @boughtOf.
  ///
  /// In en, this message translates to:
  /// **'{done} of {total} bought'**
  String boughtOf(int done, int total);

  /// No description provided for @emptyBoard.
  ///
  /// In en, this message translates to:
  /// **'Nothing on the board yet. Add a note, something to buy or an event.'**
  String get emptyBoard;

  /// No description provided for @you.
  ///
  /// In en, this message translates to:
  /// **'You'**
  String get you;

  /// No description provided for @welcomeBack.
  ///
  /// In en, this message translates to:
  /// **'Welcome back'**
  String get welcomeBack;

  /// No description provided for @boardTitle.
  ///
  /// In en, this message translates to:
  /// **'Family Board'**
  String get boardTitle;

  /// No description provided for @boardTagline.
  ///
  /// In en, this message translates to:
  /// **'Notes, lists and plans for home'**
  String get boardTagline;

  /// No description provided for @orDivider.
  ///
  /// In en, this message translates to:
  /// **'or'**
  String get orDivider;

  /// No description provided for @continueGoogle.
  ///
  /// In en, this message translates to:
  /// **'Continue with Google'**
  String get continueGoogle;

  /// No description provided for @continuePhone.
  ///
  /// In en, this message translates to:
  /// **'Continue with phone number'**
  String get continuePhone;

  /// No description provided for @newHere.
  ///
  /// In en, this message translates to:
  /// **'New here?'**
  String get newHere;

  /// No description provided for @createAccountLink.
  ///
  /// In en, this message translates to:
  /// **'Create an account'**
  String get createAccountLink;

  /// No description provided for @showPassword.
  ///
  /// In en, this message translates to:
  /// **'Show'**
  String get showPassword;

  /// No description provided for @hidePassword.
  ///
  /// In en, this message translates to:
  /// **'Hide'**
  String get hidePassword;

  /// No description provided for @joinTitle.
  ///
  /// In en, this message translates to:
  /// **'Join the board'**
  String get joinTitle;

  /// No description provided for @joinSub.
  ///
  /// In en, this message translates to:
  /// **'One account for La Familia\nand the Family Board'**
  String get joinSub;

  /// No description provided for @createAccount.
  ///
  /// In en, this message translates to:
  /// **'Create account'**
  String get createAccount;

  /// No description provided for @yourName.
  ///
  /// In en, this message translates to:
  /// **'Your name'**
  String get yourName;

  /// No description provided for @passwordRule.
  ///
  /// In en, this message translates to:
  /// **'At least 6 characters. We will email you a link to verify your address.'**
  String get passwordRule;

  /// No description provided for @haveAccount.
  ///
  /// In en, this message translates to:
  /// **'Already have an account?'**
  String get haveAccount;

  /// No description provided for @phoneTitle.
  ///
  /// In en, this message translates to:
  /// **'Your phone number'**
  String get phoneTitle;

  /// No description provided for @phoneSubtitle.
  ///
  /// In en, this message translates to:
  /// **'We will send a 6-digit code by SMS to check it is you.'**
  String get phoneSubtitle;

  /// No description provided for @phoneNumber.
  ///
  /// In en, this message translates to:
  /// **'Phone number'**
  String get phoneNumber;

  /// No description provided for @sendCode.
  ///
  /// In en, this message translates to:
  /// **'Send code'**
  String get sendCode;

  /// No description provided for @phoneHintNumber.
  ///
  /// In en, this message translates to:
  /// **'Choose your country, then type the number without the first 0.'**
  String get phoneHintNumber;

  /// No description provided for @codeTitle.
  ///
  /// In en, this message translates to:
  /// **'Enter the code'**
  String get codeTitle;

  /// No description provided for @sentTo.
  ///
  /// In en, this message translates to:
  /// **'Sent to {number}'**
  String sentTo(String number);

  /// No description provided for @wrongNumber.
  ///
  /// In en, this message translates to:
  /// **'Wrong number?'**
  String get wrongNumber;

  /// No description provided for @resendIn.
  ///
  /// In en, this message translates to:
  /// **'Resend code in {time}'**
  String resendIn(String time);

  /// No description provided for @resendCode.
  ///
  /// In en, this message translates to:
  /// **'Resend code'**
  String get resendCode;

  /// No description provided for @verify.
  ///
  /// In en, this message translates to:
  /// **'Verify'**
  String get verify;

  /// No description provided for @codeHint.
  ///
  /// In en, this message translates to:
  /// **'When the SMS arrives, the code is filled in for you.'**
  String get codeHint;

  /// No description provided for @lastStepTitle.
  ///
  /// In en, this message translates to:
  /// **'One last step'**
  String get lastStepTitle;

  /// No description provided for @lastStepSub.
  ///
  /// In en, this message translates to:
  /// **'This is how your family will see you on the board.'**
  String get lastStepSub;

  /// No description provided for @addPhoto.
  ///
  /// In en, this message translates to:
  /// **'Add a photo (optional)'**
  String get addPhoto;

  /// No description provided for @status.
  ///
  /// In en, this message translates to:
  /// **'Status'**
  String get status;

  /// No description provided for @continueButton.
  ///
  /// In en, this message translates to:
  /// **'Continue'**
  String get continueButton;

  /// No description provided for @signedInWith.
  ///
  /// In en, this message translates to:
  /// **'Signed in with {number}'**
  String signedInWith(String number);

  /// No description provided for @back.
  ///
  /// In en, this message translates to:
  /// **'Back'**
  String get back;

  /// No description provided for @errName.
  ///
  /// In en, this message translates to:
  /// **'Please write your name.'**
  String get errName;

  /// No description provided for @errBadEmail.
  ///
  /// In en, this message translates to:
  /// **'Enter a valid email address.'**
  String get errBadEmail;

  /// No description provided for @errWeakPassword.
  ///
  /// In en, this message translates to:
  /// **'The password needs at least 6 characters.'**
  String get errWeakPassword;

  /// No description provided for @errEmailInUse.
  ///
  /// In en, this message translates to:
  /// **'This email already has an account. Sign in instead.'**
  String get errEmailInUse;

  /// No description provided for @errGoogleNotSetUp.
  ///
  /// In en, this message translates to:
  /// **'Google sign-in is not set up for this app yet.'**
  String get errGoogleNotSetUp;

  /// No description provided for @errGoogleFailed.
  ///
  /// In en, this message translates to:
  /// **'Google sign-in did not work. Try again.'**
  String get errGoogleFailed;

  /// No description provided for @errInvalidNumber.
  ///
  /// In en, this message translates to:
  /// **'Check the number: choose the country, then type it without the first 0.'**
  String get errInvalidNumber;

  /// No description provided for @errNotAllowed.
  ///
  /// In en, this message translates to:
  /// **'SMS sign-in is not available for this number yet. Use Google or email for now.'**
  String get errNotAllowed;

  /// No description provided for @errTooMany.
  ///
  /// In en, this message translates to:
  /// **'Too many tries. Wait a little, then try again.'**
  String get errTooMany;

  /// No description provided for @errWrongCode.
  ///
  /// In en, this message translates to:
  /// **'That code is not right. Check the SMS and try again.'**
  String get errWrongCode;

  /// No description provided for @errCodeExpired.
  ///
  /// In en, this message translates to:
  /// **'This code has expired. Tap Resend code.'**
  String get errCodeExpired;

  /// No description provided for @errNetwork.
  ///
  /// In en, this message translates to:
  /// **'No internet connection. Check it and try again.'**
  String get errNetwork;

  /// No description provided for @errFailed.
  ///
  /// In en, this message translates to:
  /// **'Something went wrong. Try again.'**
  String get errFailed;
}

class _AppLocalizationsDelegate
    extends LocalizationsDelegate<AppLocalizations> {
  const _AppLocalizationsDelegate();

  @override
  Future<AppLocalizations> load(Locale locale) {
    return SynchronousFuture<AppLocalizations>(lookupAppLocalizations(locale));
  }

  @override
  bool isSupported(Locale locale) =>
      <String>['ar', 'en'].contains(locale.languageCode);

  @override
  bool shouldReload(_AppLocalizationsDelegate old) => false;
}

AppLocalizations lookupAppLocalizations(Locale locale) {
  // Lookup logic when only language code is specified.
  switch (locale.languageCode) {
    case 'ar':
      return AppLocalizationsAr();
    case 'en':
      return AppLocalizationsEn();
  }

  throw FlutterError(
    'AppLocalizations.delegate failed to load unsupported locale "$locale". This is likely '
    'an issue with the localizations generation tool. Please file an issue '
    'on GitHub with a reproducible sample app and the gen-l10n configuration '
    'that was used.',
  );
}
