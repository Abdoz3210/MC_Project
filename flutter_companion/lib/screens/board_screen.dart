import 'dart:async';

import 'package:material_ui/material_ui.dart';

import '../data/board_models.dart';
import '../data/board_rules.dart';
import '../data/board_source.dart';
import '../data/chat_models.dart';
import '../data/chat_source.dart';
import '../l10n/app_localizations.dart';
import 'add_item_sheet.dart';

/// The family board: notes, a shared shopping list and events, live for everyone in the chat.
class BoardScreen extends StatefulWidget {
  const BoardScreen({
    super.key,
    required this.userId,
    required this.board,
    required this.chats,
  });

  final String userId;
  final BoardSource board;
  final ChatSource chats;

  @override
  State<BoardScreen> createState() => BoardScreenState();
}

/// Public so the home screen can open "Add to board" when text is shared into the app.
class BoardScreenState extends State<BoardScreen> {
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
    final messenger = ScaffoldMessenger.of(context);
    if (_chats.isEmpty) {
      messenger.showSnackBar(SnackBar(content: Text(t.needChat)));
      return;
    }
    final item = await showModalBottomSheet<BoardItem>(
      context: context,
      isScrollControlled: true,
      showDragHandle: true,
      builder: (_) => AddItemSheet(
        userId: widget.userId,
        chats: _chats,
        initialText: text,
        initialConversationId: conversationId,
      ),
    );
    if (item == null) return;
    await widget.board.add(item);
    messenger.showSnackBar(SnackBar(content: Text(t.itemSaved)));
  }

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    return DefaultTabController(
      length: 3,
      child: Scaffold(
        appBar: AppBar(
          title: Text(t.board),
          bottom: TabBar(tabs: [
            Tab(icon: const Icon(Icons.sticky_note_2_outlined), text: t.notes),
            Tab(icon: const Icon(Icons.shopping_cart_outlined), text: t.shopping),
            Tab(icon: const Icon(Icons.event_outlined), text: t.events),
          ]),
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
            return TabBarView(children: [
              _list(context, BoardRules.section(all, BoardKind.note), t.emptyNotes),
              _shopping(context, BoardRules.section(all, BoardKind.shopping)),
              _list(context, BoardRules.section(all, BoardKind.event), t.emptyEvents),
            ]);
          },
        ),
      ),
    );
  }

  Widget _shopping(BuildContext context, List<BoardItem> items) {
    final t = AppLocalizations.of(context)!;
    if (items.isEmpty) return Center(child: Text(t.emptyShopping));
    return ListView(
      padding: const EdgeInsets.only(bottom: 96),
      children: [
        Padding(
          padding: const EdgeInsetsDirectional.fromSTEB(16, 12, 16, 4),
          child: Text(t.toBuy(BoardRules.remaining(items)),
              style: Theme.of(context).textTheme.labelLarge),
        ),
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
    );
  }

  Widget _list(BuildContext context, List<BoardItem> items, String empty) {
    if (items.isEmpty) return Center(child: Text(empty));
    final dates = MaterialLocalizations.of(context);
    return ListView.separated(
      padding: const EdgeInsets.only(bottom: 96),
      itemCount: items.length,
      separatorBuilder: (_, _) => const Divider(height: 1),
      itemBuilder: (context, i) {
        final item = items[i];
        final day = item.eventAt;
        return ListTile(
          key: Key('item-${item.id}'),
          leading: day == null
              ? Icon(item.kind == BoardKind.event ? Icons.event_outlined : Icons.sticky_note_2_outlined)
              : _DayBadge(DateTime.fromMillisecondsSinceEpoch(day)),
          title: Text(item.text),
          subtitle: Text([
            if (day != null) dates.formatMediumDate(DateTime.fromMillisecondsSinceEpoch(day)),
            _byLine(context, item),
          ].join(' · ')),
          trailing: _deleteButton(context, item),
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

  Widget? _deleteButton(BuildContext context, BoardItem item) {
    if (!BoardRules.canDelete(item, widget.userId)) return null;
    return IconButton(
      icon: const Icon(Icons.delete_outline),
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
    final colors = Theme.of(context).colorScheme;
    return Container(
      width: 40,
      height: 40,
      alignment: Alignment.center,
      decoration: BoxDecoration(
        color: colors.primaryContainer,
        borderRadius: BorderRadius.circular(10),
      ),
      child: Text('${day.day}',
          style: TextStyle(fontWeight: FontWeight.bold, color: colors.onPrimaryContainer)),
    );
  }
}
