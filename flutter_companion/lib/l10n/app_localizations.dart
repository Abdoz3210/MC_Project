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
