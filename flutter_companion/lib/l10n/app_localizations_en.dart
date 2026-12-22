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
}
