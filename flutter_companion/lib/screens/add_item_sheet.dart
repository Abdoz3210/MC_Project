import 'package:material_ui/material_ui.dart';

import '../data/board_models.dart';
import '../data/board_rules.dart';
import '../data/chat_models.dart';
import '../l10n/app_localizations.dart';

/// Bottom sheet to add one item. Returns the new [BoardItem], or null when cancelled.
/// Shared text arrives already filled in, with a guessed list (shopping, event or note).
class AddItemSheet extends StatefulWidget {
  const AddItemSheet({
    super.key,
    required this.userId,
    required this.chats,
    this.initialText = '',
    this.initialConversationId,
  });

  final String userId;

  /// The family groups to share with: the user's chats from La Familia.
  final List<ConversationSummary> chats;
  final String initialText;
  final String? initialConversationId;

  @override
  State<AddItemSheet> createState() => _AddItemSheetState();
}

class _AddItemSheetState extends State<AddItemSheet> {
  late final TextEditingController _text = TextEditingController(text: widget.initialText);
  late BoardKind _kind =
      widget.initialText.isEmpty ? BoardKind.note : BoardRules.guessKind(widget.initialText);
  late String _chatId = widget.chats.any((c) => c.id == widget.initialConversationId)
      ? widget.initialConversationId!
      : widget.chats.first.id;
  DateTime? _day;
  bool _showError = false;

  @override
  void dispose() {
    _text.dispose();
    super.dispose();
  }

  Future<void> _pickDay() async {
    final now = DateTime.now();
    final day = await showDatePicker(
      context: context,
      initialDate: _day ?? now,
      firstDate: DateTime(now.year - 1),
      lastDate: DateTime(now.year + 2),
    );
    if (day != null) setState(() => _day = day);
  }

  void _save() {
    final text = BoardRules.cleanText(_text.text);
    if (text == null) {
      setState(() => _showError = true);
      return;
    }
    final chat = widget.chats.firstWhere((c) => c.id == _chatId);
    Navigator.of(context).pop(BoardItem(
      id: '',
      kind: _kind,
      text: text,
      // Everyone in the chosen chat sees it; the sender is always one of them.
      members: {...chat.members, widget.userId}.toList(),
      conversationId: chat.id,
      createdBy: widget.userId,
      createdByName: chat.myName,
      createdAt: DateTime.now().millisecondsSinceEpoch,
      eventAt: _kind == BoardKind.event ? _day?.millisecondsSinceEpoch : null,
    ));
  }

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    final dates = MaterialLocalizations.of(context);
    return Padding(
      // Stay above the keyboard.
      padding: EdgeInsets.only(bottom: MediaQuery.viewInsetsOf(context).bottom),
      child: SingleChildScrollView(
        padding: const EdgeInsets.fromLTRB(20, 8, 20, 20),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.stretch,
          spacing: 16,
          children: [
            Text(t.addItem, style: Theme.of(context).textTheme.titleLarge),
            SegmentedButton<BoardKind>(
              segments: [
                ButtonSegment(value: BoardKind.note, icon: const Icon(Icons.sticky_note_2_outlined), label: Text(t.notes)),
                ButtonSegment(value: BoardKind.shopping, icon: const Icon(Icons.shopping_cart_outlined), label: Text(t.shopping)),
                ButtonSegment(value: BoardKind.event, icon: const Icon(Icons.event_outlined), label: Text(t.events)),
              ],
              selected: {_kind},
              showSelectedIcon: false,
              onSelectionChanged: (s) => setState(() => _kind = s.first),
            ),
            TextField(
              key: const Key('boardText'),
              controller: _text,
              minLines: 1,
              maxLines: 4,
              autofocus: widget.initialText.isEmpty,
              decoration: InputDecoration(
                labelText: t.itemText,
                errorText: _showError ? t.itemEmpty : null,
                border: const OutlineInputBorder(),
              ),
            ),
            if (_kind == BoardKind.event)
              OutlinedButton.icon(
                icon: const Icon(Icons.calendar_today_outlined),
                label: Text(_day == null ? t.pickDate : dates.formatMediumDate(_day!)),
                onPressed: _pickDay,
              ),
            DropdownButtonFormField<String>(
              key: const Key('shareWith'),
              initialValue: _chatId,
              decoration: InputDecoration(labelText: t.shareWith, border: const OutlineInputBorder()),
              items: [
                for (final c in widget.chats) DropdownMenuItem(value: c.id, child: Text(c.title)),
              ],
              onChanged: (id) => setState(() => _chatId = id ?? _chatId),
            ),
            Row(
              mainAxisAlignment: MainAxisAlignment.end,
              spacing: 8,
              children: [
                TextButton(onPressed: () => Navigator.of(context).pop(), child: Text(t.cancel)),
                FilledButton(key: const Key('saveItem'), onPressed: _save, child: Text(t.save)),
              ],
            ),
          ],
        ),
      ),
    );
  }
}
