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

  @override
  String get board => 'Board';

  @override
  String get notes => 'Notes';

  @override
  String get shopping => 'Shopping';

  @override
  String get events => 'Events';

  @override
  String get addItem => 'Add to board';

  @override
  String get itemText => 'What should the family know?';

  @override
  String get itemEmpty => 'Write something first.';

  @override
  String get shareWith => 'Share with';

  @override
  String get pickDate => 'Pick a day';

  @override
  String get save => 'Save';

  @override
  String get cancel => 'Cancel';

  @override
  String get delete => 'Delete';

  @override
  String get emptyNotes => 'No notes yet.';

  @override
  String get emptyShopping => 'The shopping list is empty.';

  @override
  String get emptyEvents => 'No upcoming events.';

  @override
  String get boardLoadFailed => 'Could not load the board.';

  @override
  String get needChat =>
      'Start a chat in La Familia first, then share with it.';

  @override
  String get itemSaved => 'Added to the board';

  @override
  String get addedByYou => 'by you';

  @override
  String addedBy(String name) {
    return 'by $name';
  }

  @override
  String toBuy(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count items left to buy',
      one: '1 item left to buy',
      zero: 'Everything is bought',
    );
    return '$_temp0';
  }

  @override
  String get changeStyle => 'Change style';

  @override
  String get style => 'Style';

  @override
  String get styleBayt => 'Bayt';

  @override
  String get styleBaytLine => 'The warm family kitchen';

  @override
  String get styleNile => 'Nile';

  @override
  String get styleNileLine => 'Calm river blues, made for evenings';

  @override
  String get styleCircle => 'Circle';

  @override
  String get styleCircleLine => 'Bright and playful, for every age';

  @override
  String get styleInk => 'Ink';

  @override
  String get styleInkLine => 'Quiet black and white with one green';

  @override
  String get modeSystem => 'Phone';

  @override
  String get modeLight => 'Light';

  @override
  String get modeDark => 'Dark';

  @override
  String get filterAll => 'All';

  @override
  String get today => 'Today';

  @override
  String get tomorrow => 'Tomorrow';

  @override
  String get noDate => 'No date';

  @override
  String boughtOf(int done, int total) {
    return '$done of $total bought';
  }

  @override
  String get emptyBoard =>
      'Nothing on the board yet. Add a note, something to buy or an event.';

  @override
  String get you => 'You';

  @override
  String get welcomeBack => 'Welcome back';

  @override
  String get boardTitle => 'Family Board';

  @override
  String get boardTagline => 'Notes, lists and plans for home';

  @override
  String get orDivider => 'or';

  @override
  String get continueGoogle => 'Continue with Google';

  @override
  String get continuePhone => 'Continue with phone number';

  @override
  String get newHere => 'New here?';

  @override
  String get createAccountLink => 'Create an account';

  @override
  String get showPassword => 'Show';

  @override
  String get hidePassword => 'Hide';

  @override
  String get joinTitle => 'Join the board';

  @override
  String get joinSub => 'One account for La Familia\nand the Family Board';

  @override
  String get createAccount => 'Create account';

  @override
  String get yourName => 'Your name';

  @override
  String get passwordRule =>
      'At least 6 characters. We will email you a link to verify your address.';

  @override
  String get haveAccount => 'Already have an account?';

  @override
  String get phoneTitle => 'Your phone number';

  @override
  String get phoneSubtitle =>
      'We will send a 6-digit code by SMS to check it is you.';

  @override
  String get phoneNumber => 'Phone number';

  @override
  String get sendCode => 'Send code';

  @override
  String get phoneHintNumber =>
      'Choose your country, then type the number without the first 0.';

  @override
  String get codeTitle => 'Enter the code';

  @override
  String sentTo(String number) {
    return 'Sent to $number';
  }

  @override
  String get wrongNumber => 'Wrong number?';

  @override
  String resendIn(String time) {
    return 'Resend code in $time';
  }

  @override
  String get resendCode => 'Resend code';

  @override
  String get verify => 'Verify';

  @override
  String get codeHint => 'When the SMS arrives, the code is filled in for you.';

  @override
  String get lastStepTitle => 'One last step';

  @override
  String get lastStepSub =>
      'This is how your family will see you on the board.';

  @override
  String get addPhoto => 'Add a photo (optional)';

  @override
  String get status => 'Status';

  @override
  String get continueButton => 'Continue';

  @override
  String signedInWith(String number) {
    return 'Signed in with $number';
  }

  @override
  String get back => 'Back';

  @override
  String get errName => 'Please write your name.';

  @override
  String get errBadEmail => 'Enter a valid email address.';

  @override
  String get errWeakPassword => 'The password needs at least 6 characters.';

  @override
  String get errEmailInUse =>
      'This email already has an account. Sign in instead.';

  @override
  String get errGoogleNotSetUp =>
      'Google sign-in is not set up for this app yet.';

  @override
  String get errGoogleFailed => 'Google sign-in did not work. Try again.';

  @override
  String get errInvalidNumber =>
      'Check the number: choose the country, then type it without the first 0.';

  @override
  String get errNotAllowed =>
      'SMS sign-in is not available for this number yet. Use Google or email for now.';

  @override
  String get errTooMany => 'Too many tries. Wait a little, then try again.';

  @override
  String get errWrongCode =>
      'That code is not right. Check the SMS and try again.';

  @override
  String get errCodeExpired => 'This code has expired. Tap Resend code.';

  @override
  String get errNetwork => 'No internet connection. Check it and try again.';

  @override
  String get errFailed => 'Something went wrong. Try again.';
}
