import 'board_models.dart';

/// Board logic as plain functions, so it is tested without Firebase or widgets.
class BoardRules {
  static const maxLength = 500;

  static const _shoppingWords = [
    'buy', 'shopping', 'grocer', 'milk', 'bread', 'eggs', 'supermarket',
    'اشتري', 'اشترى', 'هات', 'جيب', 'لبن', 'عيش', 'خبز', 'بيض', 'سوبر ماركت',
  ];

  static const _eventWords = [
    'tomorrow', 'tonight', 'meeting', 'appointment', 'birthday', 'party', 'dinner at',
    'بكرة', 'بكره', 'غدا', 'غداً', 'موعد', 'عيد ميلاد', 'حفلة', 'الساعة',
  ];

  static final _time = RegExp(r'\b\d{1,2}(:\d{2})?\s?(am|pm)\b');

  /// First guess for a shared message: "buy milk" → shopping, "dinner tomorrow" → event.
  /// The user can still change it before saving.
  static BoardKind guessKind(String text) {
    final t = text.toLowerCase();
    if (_shoppingWords.any(t.contains)) return BoardKind.shopping;
    if (_eventWords.any(t.contains) || _time.hasMatch(t)) return BoardKind.event;
    return BoardKind.note;
  }

  /// Trimmed text, or null when there is nothing to save. Very long text is cut.
  static String? cleanText(String raw) {
    final text = raw.trim();
    if (text.isEmpty) return null;
    return text.length > maxLength ? text.substring(0, maxLength) : text;
  }

  /// Only the person who added an item may remove it (same as the Firestore rules).
  static bool canDelete(BoardItem item, String userId) => item.createdBy == userId;

  /// The items of one list, in the order the board shows them:
  /// shopping → still to buy first, then newest; events → soonest date first;
  /// notes → newest first.
  static List<BoardItem> section(List<BoardItem> all, BoardKind kind) {
    final list = all.where((i) => i.kind == kind).toList();
    int newest(BoardItem a, BoardItem b) => b.createdAt.compareTo(a.createdAt);
    switch (kind) {
      case BoardKind.shopping:
        list.sort((a, b) => a.done == b.done ? newest(a, b) : (a.done ? 1 : -1));
      case BoardKind.event:
        list.sort((a, b) {
          final x = a.eventAt, y = b.eventAt;
          if (x == null && y == null) return newest(a, b);
          if (x == null) return 1;
          if (y == null) return -1;
          return x.compareTo(y);
        });
      case BoardKind.note:
        list.sort(newest);
    }
    return list;
  }

  /// "2 of 5 bought" counter for the shopping tab.
  static int remaining(List<BoardItem> shopping) => shopping.where((i) => !i.done).length;
}
