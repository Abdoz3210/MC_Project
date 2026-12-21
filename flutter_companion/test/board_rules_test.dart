import 'package:flutter_test/flutter_test.dart';
import 'package:la_familia_flutter/data/board_models.dart';
import 'package:la_familia_flutter/data/board_rules.dart';

BoardItem item(String id, BoardKind kind, {int createdAt = 0, bool done = false, int? eventAt, String by = 'me'}) =>
    BoardItem(
      id: id,
      kind: kind,
      text: id,
      members: const ['me', 'mona'],
      conversationId: 'c1',
      createdBy: by,
      createdByName: by,
      createdAt: createdAt,
      done: done,
      eventAt: eventAt,
    );

void main() {
  group('guessKind', () {
    test('shopping words, English and Arabic', () {
      expect(BoardRules.guessKind('Can you buy milk on the way?'), BoardKind.shopping);
      expect(BoardRules.guessKind('هات عيش وانت جاي'), BoardKind.shopping);
    });

    test('dates and times become events', () {
      expect(BoardRules.guessKind('Dinner at grandma tomorrow'), BoardKind.event);
      expect(BoardRules.guessKind('Dentist 5:30 pm'), BoardKind.event);
      expect(BoardRules.guessKind('عيد ميلاد سارة الجمعة'), BoardKind.event);
    });

    test('anything else is a note', () {
      expect(BoardRules.guessKind('The wifi password is on the fridge'), BoardKind.note);
    });
  });

  test('cleanText trims, rejects blanks and cuts very long text', () {
    expect(BoardRules.cleanText('  Call the plumber  '), 'Call the plumber');
    expect(BoardRules.cleanText('   '), isNull);
    expect(BoardRules.cleanText('x' * 600)!.length, BoardRules.maxLength);
  });

  test('only the person who added an item can delete it', () {
    expect(BoardRules.canDelete(item('a', BoardKind.note, by: 'me'), 'me'), isTrue);
    expect(BoardRules.canDelete(item('a', BoardKind.note, by: 'mona'), 'me'), isFalse);
  });

  test('shopping: still to buy first, then newest', () {
    final all = [
      item('old', BoardKind.shopping, createdAt: 1),
      item('bought', BoardKind.shopping, createdAt: 9, done: true),
      item('new', BoardKind.shopping, createdAt: 5),
      item('note', BoardKind.note),
    ];
    final list = BoardRules.section(all, BoardKind.shopping);
    expect(list.map((i) => i.id), ['new', 'old', 'bought']);
    expect(BoardRules.remaining(list), 2);
  });

  test('events: soonest day first, undated last', () {
    final all = [
      item('later', BoardKind.event, eventAt: 300),
      item('undated', BoardKind.event, createdAt: 50),
      item('soon', BoardKind.event, eventAt: 100),
    ];
    expect(BoardRules.section(all, BoardKind.event).map((i) => i.id), ['soon', 'later', 'undated']);
  });

  test('notes: newest first', () {
    final all = [item('a', BoardKind.note, createdAt: 1), item('b', BoardKind.note, createdAt: 2)];
    expect(BoardRules.section(all, BoardKind.note).map((i) => i.id), ['b', 'a']);
  });

  test('a Firestore map round-trips', () {
    final original = item('x', BoardKind.event, createdAt: 7, eventAt: 42);
    final back = BoardItem.fromMap('x', Map<String, dynamic>.from(original.toMap()));
    expect(back.kind, BoardKind.event);
    expect(back.eventAt, 42);
    expect(back.members, ['me', 'mona']);
  });
}
