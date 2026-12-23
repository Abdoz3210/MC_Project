import 'dart:async';

import 'package:flutter_test/flutter_test.dart';
import 'package:la_familia_flutter/data/board_models.dart';
import 'package:la_familia_flutter/data/board_source.dart';
import 'package:la_familia_flutter/data/chat_models.dart';
import 'package:la_familia_flutter/data/chat_source.dart';
import 'package:la_familia_flutter/data/share_inbox.dart';
import 'package:la_familia_flutter/l10n/app_localizations.dart';
import 'package:la_familia_flutter/screens/home_shell.dart';
import 'package:la_familia_flutter/theme.dart';
import 'package:material_ui/material_ui.dart';

/// In-memory board: no Firebase in tests. Every change is pushed to the screen.
class FakeBoardSource implements BoardSource {
  FakeBoardSource(this.list);

  final List<BoardItem> list;
  final added = <BoardItem>[];
  final _changes = StreamController<List<BoardItem>>.broadcast();

  @override
  Stream<List<BoardItem>> items(String userId) async* {
    yield List.of(list);
    yield* _changes.stream;
  }

  @override
  Future<void> add(BoardItem item) async {
    added.add(item);
    list.add(item);
    _changes.add(List.of(list));
  }

  @override
  Future<void> setDone(String id, bool done) async {
    final i = list.indexWhere((e) => e.id == id);
    list[i] = list[i].copyWith(done: done);
    _changes.add(List.of(list));
  }

  @override
  Future<void> remove(String id) async {
    list.removeWhere((e) => e.id == id);
    _changes.add(List.of(list));
  }
}

class FakeChats implements ChatSource {
  FakeChats(this.list);
  final List<ConversationSummary> list;

  @override
  Stream<List<ConversationSummary>> conversations(String userId) => Stream.value(list);

  @override
  Stream<List<ChatMessage>> messages(String conversationId) => Stream.value(const []);
}

class FakeShares implements ShareInbox {
  FakeShares([this.first]);
  final SharedText? first;
  final controller = StreamController<SharedText>.broadcast();

  @override
  Future<SharedText?> initial() async => first;

  @override
  Stream<SharedText> get shares => controller.stream;
}

const chats = [
  ConversationSummary(id: 'c1', title: 'Mona', lastMessageText: '', lastMessageAt: 2, members: ['me', 'mona'], myName: 'Abdo'),
  ConversationSummary(id: 'c2', title: 'Karim', lastMessageText: '', lastMessageAt: 1, members: ['me', 'karim'], myName: 'Abdo'),
];

BoardItem shop(String id, {bool done = false, String by = 'me'}) => BoardItem(
      id: id,
      kind: BoardKind.shopping,
      text: id,
      members: const ['me', 'mona'],
      conversationId: 'c1',
      createdBy: by,
      createdByName: by == 'me' ? 'Abdo' : 'Mona',
      createdAt: 1,
      done: done,
    );

// The real app theme, so layout problems caused by it show up here too.
Widget app(Widget home, {Locale locale = const Locale('en')}) => MaterialApp(
      theme: lightTheme,
      locale: locale,
      localizationsDelegates: [
        AppLocalizations.delegate,
        ...GlobalMaterialLocalizations.delegates,
      ],
      supportedLocales: AppLocalizations.supportedLocales,
      home: home,
    );

Widget shell(FakeBoardSource board, {FakeShares? shares, List<ConversationSummary> chatList = chats}) => HomeShell(
      userId: 'me',
      chats: FakeChats(chatList),
      board: board,
      shares: shares ?? FakeShares(),
      onSignOut: () {},
    );

void main() {
  testWidgets('shopping tab lists items and counts what is left to buy', (tester) async {
    final board = FakeBoardSource([shop('Milk'), shop('Eggs', done: true), shop('Bread', by: 'mona')]);
    await tester.pumpWidget(app(shell(board)));
    await tester.pumpAndSettle();

    await tester.tap(find.text('Shopping'));
    await tester.pumpAndSettle();
    expect(find.text('Milk'), findsOneWidget);
    expect(find.text('2 items left to buy'), findsOneWidget);
    expect(find.text('by Mona · Mona'), findsOneWidget);
  });

  testWidgets('ticking an item marks it bought for everyone', (tester) async {
    final board = FakeBoardSource([shop('Milk')]);
    await tester.pumpWidget(app(shell(board)));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Shopping'));
    await tester.pumpAndSettle();

    await tester.tap(find.byType(Checkbox));
    await tester.pumpAndSettle();
    expect(board.list.single.done, isTrue);
    expect(find.text('Everything is bought'), findsOneWidget);
  });

  testWidgets('only your own items can be deleted', (tester) async {
    final board = FakeBoardSource([shop('Milk'), shop('Bread', by: 'mona')]);
    await tester.pumpWidget(app(shell(board)));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Shopping'));
    await tester.pumpAndSettle();

    expect(find.byTooltip('Delete'), findsOneWidget);
    await tester.tap(find.byTooltip('Delete'));
    await tester.pumpAndSettle();
    expect(board.list.map((i) => i.id), ['Bread']);
  });

  testWidgets('a message shared from La Familia opens the add sheet, guessed and filled in', (tester) async {
    final board = FakeBoardSource([]);
    final shares = FakeShares(const SharedText('Buy bread on the way home', conversationId: 'c2'));
    await tester.pumpWidget(app(shell(board, shares: shares)));
    await tester.pumpAndSettle();

    expect(find.text('Buy bread on the way home'), findsOneWidget); // in the text field
    await tester.tap(find.byKey(const Key('saveItem')));
    await tester.pumpAndSettle();

    final saved = board.added.single;
    expect(saved.kind, BoardKind.shopping);
    expect(saved.conversationId, 'c2');
    expect(saved.members, containsAll(['me', 'karim']));
    expect(saved.createdBy, 'me');
    expect(find.text('Added to the board'), findsOneWidget);
  });

  testWidgets('an empty item is not saved', (tester) async {
    final board = FakeBoardSource([]);
    await tester.pumpWidget(app(shell(board)));
    await tester.pumpAndSettle();

    await tester.tap(find.text('Add to board'));
    await tester.pumpAndSettle();
    await tester.tap(find.byKey(const Key('saveItem')));
    await tester.pumpAndSettle();
    expect(find.text('Write something first.'), findsOneWidget);
    expect(board.added, isEmpty);
  });

  testWidgets('without any chat the board explains what to do', (tester) async {
    await tester.pumpWidget(app(shell(FakeBoardSource([]), chatList: const [])));
    await tester.pumpAndSettle();

    await tester.tap(find.text('Add to board'));
    await tester.pumpAndSettle();
    expect(find.text('Start a chat in La Familia first, then share with it.'), findsOneWidget);
  });

  testWidgets('Arabic: board tabs are translated and the layout is right-to-left', (tester) async {
    await tester.pumpWidget(app(shell(FakeBoardSource([])), locale: const Locale('ar')));
    await tester.pumpAndSettle();

    expect(find.text('المشتريات'), findsOneWidget);
    expect(Directionality.of(tester.element(find.text('المشتريات'))), TextDirection.rtl);
  });
}
