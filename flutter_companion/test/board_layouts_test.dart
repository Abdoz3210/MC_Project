import 'package:flutter_test/flutter_test.dart';
import 'package:la_familia_flutter/data/board_models.dart';
import 'package:la_familia_flutter/l10n/app_localizations.dart';
import 'package:la_familia_flutter/theme.dart';
import 'package:material_ui/material_ui.dart';

import 'board_screen_test.dart' show FakeBoardSource, shell, shop;

BoardItem note(String id, {BoardKind kind = BoardKind.note, int? at}) => BoardItem(
  id: id,
  kind: kind,
  text: id,
  members: const ['me', 'mona'],
  conversationId: 'c1',
  createdBy: 'mona',
  createdByName: 'Mona',
  createdAt: 1,
  eventAt: at,
);

Widget styled(AppStyle style, Widget home) => MaterialApp(
  theme: buildTheme(style, Brightness.light),
  locale: const Locale('en'),
  localizationsDelegates: [AppLocalizations.delegate, ...GlobalMaterialLocalizations.delegates],
  supportedLocales: AppLocalizations.supportedLocales,
  home: home,
);

void main() {
  final tonight = DateTime.now().copyWith(hour: 20, minute: 0, second: 0, millisecond: 0, microsecond: 0);

  List<BoardItem> items() => [
    shop('Milk'),
    shop('Bread', done: true),
    note('Wi-Fi is on the router'),
    note('Dinner at home', kind: BoardKind.event, at: tonight.millisecondsSinceEpoch),
  ];

  testWidgets('Nile: one page with the events timeline, the shopping card and notes, no tabs', (tester) async {
    final board = FakeBoardSource(items());
    await tester.pumpWidget(styled(AppStyle.nile, shell(board)));
    await tester.pumpAndSettle();

    expect(find.byType(TabBar), findsNothing);
    expect(find.text('Today'), findsOneWidget);
    expect(find.text('Dinner at home'), findsOneWidget);
    expect(find.text('1 of 2 bought'), findsOneWidget);
    expect(find.text('Wi-Fi is on the router'), findsOneWidget);

    await tester.tap(find.text('Milk'));
    await tester.pumpAndSettle();
    expect(find.text('2 of 2 bought'), findsOneWidget);
  });

  testWidgets('Circle: the chips filter the cards, and the shopping card ticks items off', (tester) async {
    final board = FakeBoardSource(items());
    await tester.pumpWidget(styled(AppStyle.circle, shell(board)));
    await tester.pumpAndSettle();

    expect(find.byType(TabBar), findsNothing);
    expect(find.text('Milk'), findsOneWidget);
    expect(find.text('Wi-Fi is on the router'), findsOneWidget);

    await tester.tap(find.widgetWithText(ChoiceChip, 'Notes'));
    await tester.pumpAndSettle();
    expect(find.text('Milk'), findsNothing);
    expect(find.text('Wi-Fi is on the router'), findsOneWidget);

    await tester.tap(find.widgetWithText(ChoiceChip, 'All'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Milk'));
    await tester.pumpAndSettle();
    expect(board.list.firstWhere((i) => i.id == 'Milk').done, isTrue);
    expect(find.text('2 of 2 bought'), findsOneWidget);
  });

  testWidgets('Ink: plain sections with who added each item, tap a row to tick it', (tester) async {
    final board = FakeBoardSource(items());
    await tester.pumpWidget(styled(AppStyle.ink, shell(board)));
    await tester.pumpAndSettle();

    expect(find.byType(TabBar), findsNothing);
    expect(find.text('SHOPPING'), findsOneWidget);
    expect(find.text('EVENTS'), findsOneWidget);
    expect(find.text('NOTES'), findsOneWidget);
    expect(find.text('You'), findsNWidgets(2)); // Milk and Bread are yours

    await tester.tap(find.text('Milk'));
    await tester.pumpAndSettle();
    expect(board.list.firstWhere((i) => i.id == 'Milk').done, isTrue);
  });

  testWidgets('an empty board explains what goes on it', (tester) async {
    await tester.pumpWidget(styled(AppStyle.ink, shell(FakeBoardSource([]))));
    await tester.pumpAndSettle();
    expect(find.textContaining('Nothing on the board yet'), findsOneWidget);
  });
}
