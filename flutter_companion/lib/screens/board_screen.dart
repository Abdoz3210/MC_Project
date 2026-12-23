import 'dart:async';

import 'package:material_ui/material_ui.dart';

import '../data/board_models.dart';
import '../data/board_rules.dart';
import '../data/board_source.dart';
import '../data/chat_models.dart';
import '../data/chat_source.dart';
import '../l10n/app_localizations.dart';
import '../theme.dart';
import '../widgets/style_sheet.dart';
import 'add_item_sheet.dart';
import 'board_layouts.dart';

/// The family board: notes, a shared shopping list and events, live for everyone in the chat.
class BoardScreen extends StatefulWidget {
  const BoardScreen({super.key, required this.userId, required this.board, required this.chats});

  final String userId;
  final BoardSource board;
  final ChatSource chats;

  @override
  State<BoardScreen> createState() => BoardScreenState();
}

/// Public so the home screen can open "Add to board" when text is shared into the app.
class BoardScreenState extends State<BoardScreen> {
  final _messenger = GlobalKey<ScaffoldMessengerState>();
  late final Stream<List<BoardItem>> _items = widget.board.items(widget.userId);
  StreamSubscription<List<ConversationSummary>>? _chatSub;
  List<ConversationSummary> _chats = const [];

  @override
  void initState() {
    super.initState();
    // Kept up to date for the "Share with" list and for showing which chat an item belongs to.
    _chatSub = widget.chats.conversations(widget.userId).listen((c) => setState(() => _chats = c));
  }

  @override
  void dispose() {
    _chatSub?.cancel();
    super.dispose();
  }

  /// Opens the add sheet, optionally filled with shared text, and saves the result.
  Future<void> openAdd({String text = '', String? conversationId}) async {
    final t = AppLocalizations.of(context)!;
    final messenger = _messenger.currentState ?? ScaffoldMessenger.of(context);
    if (_chats.isEmpty) {
      messenger.showSnackBar(SnackBar(content: Text(t.needChat)));
      return;
    }
    final item = await showModalBottomSheet<BoardItem>(
      context: context,
      isScrollControlled: true,
      showDragHandle: true,
      builder: (_) =>
          AddItemSheet(userId: widget.userId, chats: _chats, initialText: text, initialConversationId: conversationId),
    );
    if (item == null) return;
    await widget.board.add(item);
    messenger.showSnackBar(SnackBar(content: Text(t.itemSaved)));
  }

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    // Bayt keeps the three tabs and the cork board; the other styles lay the board out in their own way.
    final style = StyleExtras.of(context).style;
    final tabs = style == AppStyle.bayt;
    final actions = BoardActions(
      byLine: (item) => _byLine(context, item),
      delete: (item, {color}) => _deleteButton(context, item, color: color),
      setDone: (item, done) => widget.board.setDone(item.id, done),
    );
    // Its own messenger, so a message shows inside this page and lifts the add button.
    return ScaffoldMessenger(
      key: _messenger,
      child: DefaultTabController(
        length: 3,
        child: Scaffold(
          appBar: AppBar(
            title: Text(t.board),
            actions: [
              if (StyleScope.maybeOf(context) case final settings?)
                IconButton(
                  icon: const Icon(Icons.palette_outlined),
                  tooltip: t.changeStyle,
                  onPressed: () => showStyleSheet(context, settings),
                ),
            ],
            bottom: !tabs
                ? null
                : TabBar(
                    tabs: [
                      Tab(icon: const Icon(Icons.sticky_note_2_outlined), text: t.notes),
                      Tab(icon: const Icon(Icons.shopping_cart_outlined), text: t.shopping),
                      Tab(icon: const Icon(Icons.event_outlined), text: t.events),
                    ],
                  ),
          ),
          floatingActionButton: FloatingActionButton.extended(
            icon: const Icon(Icons.add),
            label: Text(t.addItem),
            onPressed: openAdd,
          ),
          body: StreamBuilder<List<BoardItem>>(
            stream: _items,
            builder: (context, snapshot) {
              if (snapshot.hasError) return Center(child: Text(t.boardLoadFailed));
              if (!snapshot.hasData) return const Center(child: CircularProgressIndicator());
              final all = snapshot.data!;
              switch (style) {
                case AppStyle.nile:
                  return NileBoard(all: all, actions: actions);
                case AppStyle.circle:
                  return CircleBoard(all: all, actions: actions);
                case AppStyle.ink:
                  return InkBoard(all: all, actions: actions, userId: widget.userId);
                case AppStyle.bayt:
                  break;
              }
              return TabBarView(
                children: [
                  _notes(context, BoardRules.section(all, BoardKind.note)),
                  _shopping(context, BoardRules.section(all, BoardKind.shopping)),
                  _list(context, BoardRules.section(all, BoardKind.event), t.emptyEvents),
                ],
              );
            },
          ),
        ),
      ),
    );
  }

  Widget _shopping(BuildContext context, List<BoardItem> items) {
    final t = AppLocalizations.of(context)!;
    if (items.isEmpty) return _EmptyNote(icon: Icons.shopping_cart_outlined, text: t.emptyShopping);
    return ListView(
      padding: const EdgeInsets.only(bottom: 96),
      children: [
        Padding(
          padding: const EdgeInsetsDirectional.fromSTEB(16, 12, 16, 4),
          child: Text(t.toBuy(BoardRules.remaining(items)), style: Theme.of(context).textTheme.labelLarge),
        ),
        Card(
          clipBehavior: Clip.antiAlias,
          child: Column(
            children: [
              for (final item in items)
                CheckboxListTile(
                  key: Key('item-${item.id}'),
                  value: item.done,
                  controlAffinity: ListTileControlAffinity.leading,
                  onChanged: (v) => widget.board.setDone(item.id, v ?? false),
                  title: Text(
                    item.text,
                    style: item.done ? const TextStyle(decoration: TextDecoration.lineThrough) : null,
                  ),
                  subtitle: Text(_byLine(context, item)),
                  secondary: _deleteButton(context, item),
                ),
            ],
          ),
        ),
      ],
    );
  }

  /// Notes look like paper pinned to the fridge door, two per row, slightly tilted.
  Widget _notes(BuildContext context, List<BoardItem> items) {
    final t = AppLocalizations.of(context)!;
    return ColoredBox(
      color: StyleExtras.of(context).cork,
      child: items.isEmpty
          ? _EmptyNote(icon: Icons.sticky_note_2_outlined, text: t.emptyNotes)
          : LayoutBuilder(
              builder: (context, box) {
                const gap = 14.0;
                final width = (box.maxWidth - 16 * 2 - gap) / 2;
                return SingleChildScrollView(
                  padding: const EdgeInsets.fromLTRB(16, 20, 16, 112),
                  child: Wrap(
                    spacing: gap,
                    runSpacing: 18,
                    children: [
                      for (var i = 0; i < items.length; i++)
                        SizedBox(
                          width: width,
                          child: _FridgeNote(
                            key: Key('item-${items[i].id}'),
                            text: items[i].text,
                            byLine: _byLine(context, items[i]),
                            paper: FamilyColors.notePapers[i % FamilyColors.notePapers.length],
                            tilt: i.isEven ? -0.035 : 0.03,
                            delete: _deleteButton(context, items[i], color: FamilyColors.noteInk),
                          ),
                        ),
                    ],
                  ),
                );
              },
            ),
    );
  }

  Widget _list(BuildContext context, List<BoardItem> items, String empty) {
    if (items.isEmpty) return _EmptyNote(icon: Icons.event_outlined, text: empty);
    final dates = MaterialLocalizations.of(context);
    return ListView.builder(
      padding: const EdgeInsets.only(top: 8, bottom: 96),
      itemCount: items.length,
      itemBuilder: (context, i) {
        final item = items[i];
        final day = item.eventAt;
        return Card(
          child: ListTile(
            key: Key('item-${item.id}'),
            leading: day == null
                ? Icon(item.kind == BoardKind.event ? Icons.event_outlined : Icons.sticky_note_2_outlined)
                : _DayBadge(DateTime.fromMillisecondsSinceEpoch(day)),
            title: Text(item.text),
            subtitle: Text(
              [
                if (day != null) dates.formatMediumDate(DateTime.fromMillisecondsSinceEpoch(day)),
                _byLine(context, item),
              ].join(' · '),
            ),
            trailing: _deleteButton(context, item),
          ),
        );
      },
    );
  }

  /// "by you · Mona" — who added it and which chat it is shared with.
  String _byLine(BuildContext context, BoardItem item) {
    final t = AppLocalizations.of(context)!;
    final by = item.createdBy == widget.userId
        ? t.addedByYou
        : t.addedBy(item.createdByName.isEmpty ? '?' : item.createdByName);
    final chat = _chats.where((c) => c.id == item.conversationId).map((c) => c.title).firstOrNull;
    return chat == null ? by : '$by · $chat';
  }

  Widget? _deleteButton(BuildContext context, BoardItem item, {Color? color}) {
    if (!BoardRules.canDelete(item, widget.userId)) return null;
    return IconButton(
      icon: Icon(Icons.delete_outline, color: color),
      tooltip: AppLocalizations.of(context)!.delete,
      onPressed: () => widget.board.remove(item.id),
    );
  }
}

/// Small calendar-page badge with the day number, for events that have a date.
class _DayBadge extends StatelessWidget {
  const _DayBadge(this.day);

  final DateTime day;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: 44,
      height: 44,
      alignment: Alignment.center,
      decoration: BoxDecoration(
        color: Theme.of(context).colorScheme.tertiaryContainer,
        borderRadius: BorderRadius.circular(12),
      ),
      child: Text(
        '${day.day}',
        style: TextStyle(
          fontFamily: StyleExtras.of(context).headingFont,
          fontSize: 20,
          color: Theme.of(context).colorScheme.onTertiaryContainer,
        ),
      ),
    );
  }
}

/// One note on the fridge door: tilted paper, a magnet on top, handwriting-style text.
class _FridgeNote extends StatelessWidget {
  const _FridgeNote({
    super.key,
    required this.text,
    required this.byLine,
    required this.paper,
    required this.tilt,
    this.delete,
  });

  final String text;
  final String byLine;
  final Color paper;
  final double tilt;
  final Widget? delete;

  @override
  Widget build(BuildContext context) {
    final magnet = Theme.of(context).colorScheme.primary;
    return Transform.rotate(
      angle: tilt,
      child: Stack(
        clipBehavior: Clip.none,
        children: [
          Container(
            constraints: const BoxConstraints(minHeight: 120),
            padding: const EdgeInsetsDirectional.fromSTEB(14, 20, 6, 10),
            decoration: BoxDecoration(
              color: paper,
              borderRadius: BorderRadius.circular(4),
              boxShadow: const [BoxShadow(color: Color(0x33000000), blurRadius: 6, offset: Offset(0, 3))],
            ),
            child: Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        text,
                        style: TextStyle(
                          fontFamily: StyleExtras.of(context).noteFont,
                          fontSize: 19,
                          height: 1.35,
                          color: FamilyColors.noteInk,
                        ),
                      ),
                      const SizedBox(height: 8),
                      Text(byLine, style: TextStyle(fontSize: 12, color: FamilyColors.noteInk.withValues(alpha: 0.7))),
                    ],
                  ),
                ),
                ?delete,
              ],
            ),
          ),
          PositionedDirectional(
            top: -6,
            start: 0,
            end: 0,
            child: Center(
              child: Container(
                width: 16,
                height: 16,
                decoration: BoxDecoration(
                  color: magnet,
                  shape: BoxShape.circle,
                  boxShadow: const [BoxShadow(color: Color(0x40000000), blurRadius: 2, offset: Offset(0, 1))],
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}

/// An empty tab: one blank paper note on the fridge saying there is nothing yet.
class _EmptyNote extends StatelessWidget {
  const _EmptyNote({required this.icon, required this.text});

  final IconData icon;
  final String text;

  @override
  Widget build(BuildContext context) {
    final magnet = Theme.of(context).colorScheme.primary;
    return Center(
      child: Padding(
        padding: const EdgeInsets.only(bottom: 80),
        child: Transform.rotate(
          angle: -0.03,
          child: Stack(
            clipBehavior: Clip.none,
            children: [
              Container(
                width: 240,
                padding: const EdgeInsets.fromLTRB(20, 26, 20, 20),
                decoration: BoxDecoration(
                  color: FamilyColors.notePapers.first,
                  borderRadius: BorderRadius.circular(4),
                  boxShadow: const [BoxShadow(color: Color(0x33000000), blurRadius: 6, offset: Offset(0, 3))],
                ),
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Icon(icon, size: 36, color: FamilyColors.noteInk.withValues(alpha: 0.6)),
                    const SizedBox(height: 10),
                    Text(
                      text,
                      textAlign: TextAlign.center,
                      style: TextStyle(
                        fontFamily: StyleExtras.of(context).noteFont,
                        fontSize: 20,
                        height: 1.35,
                        color: FamilyColors.noteInk,
                      ),
                    ),
                  ],
                ),
              ),
              PositionedDirectional(
                top: -6,
                start: 0,
                end: 0,
                child: Center(
                  child: Container(
                    width: 16,
                    height: 16,
                    decoration: BoxDecoration(
                      color: magnet,
                      shape: BoxShape.circle,
                      boxShadow: const [BoxShadow(color: Color(0x40000000), blurRadius: 2, offset: Offset(0, 1))],
                    ),
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
