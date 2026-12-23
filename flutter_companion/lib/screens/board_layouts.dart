import 'package:intl/intl.dart';
import 'package:material_ui/material_ui.dart';

import '../data/board_models.dart';
import '../data/board_rules.dart';
import '../l10n/app_localizations.dart';
import '../theme.dart';

/// What every board layout can do with an item. The board screen owns the data and passes these in.
class BoardActions {
  const BoardActions({required this.byLine, required this.delete, required this.setDone});

  /// "by you · Mona": who added it and which chat it is shared with.
  final String Function(BoardItem item) byLine;

  /// The delete button, or null when the item is not yours.
  final Widget? Function(BoardItem item, {Color? color}) delete;

  /// Ticks a shopping item off (or back on) for everyone.
  final void Function(BoardItem item, bool done) setDone;
}

/// "Today", "Tomorrow", or a short weekday and date.
String dayLabel(BuildContext context, DateTime day) {
  final t = AppLocalizations.of(context)!;
  final now = DateTime.now();
  final today = DateTime(now.year, now.month, now.day);
  final d = DateTime(day.year, day.month, day.day);
  final diff = d.difference(today).inDays;
  if (diff == 0) return t.today;
  if (diff == 1) return t.tomorrow;
  final locale = Localizations.localeOf(context).toLanguageTag();
  return diff > 1 && diff < 7 ? DateFormat.E(locale).format(day) : DateFormat.MMMd(locale).format(day);
}

/// The time of an event, or null when it was saved for a whole day (midnight).
String? timeLabel(BuildContext context, DateTime day) {
  if (day.hour == 0 && day.minute == 0) return null;
  return MaterialLocalizations.of(context).formatTimeOfDay(TimeOfDay.fromDateTime(day));
}

DateTime? _when(BoardItem item) => item.eventAt == null ? null : DateTime.fromMillisecondsSinceEpoch(item.eventAt!);

class _Empty extends StatelessWidget {
  const _Empty();

  @override
  Widget build(BuildContext context) {
    final colors = Theme.of(context).colorScheme;
    return Center(
      child: Padding(
        padding: const EdgeInsets.fromLTRB(32, 0, 32, 80),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(Icons.dashboard_outlined, size: 40, color: colors.onSurfaceVariant),
            const SizedBox(height: 12),
            Text(
              AppLocalizations.of(context)!.emptyBoard,
              textAlign: TextAlign.center,
              style: Theme.of(context).textTheme.bodyLarge?.copyWith(color: colors.onSurfaceVariant),
            ),
          ],
        ),
      ),
    );
  }
}

// ---------------------------------------------------------------------------------------------
// Nile: one calm page. Events on a timeline with the day on the side, then the shopping list
// as a single card, then notes.
// ---------------------------------------------------------------------------------------------

class NileBoard extends StatelessWidget {
  const NileBoard({super.key, required this.all, required this.actions});

  final List<BoardItem> all;
  final BoardActions actions;

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    final events = BoardRules.section(all, BoardKind.event);
    final shopping = BoardRules.section(all, BoardKind.shopping);
    final notes = BoardRules.section(all, BoardKind.note);
    if (all.isEmpty) return const _Empty();
    final colors = Theme.of(context).colorScheme;
    final text = Theme.of(context).textTheme;
    final r = BorderRadius.circular(StyleExtras.of(context).corner);

    Widget header(String label) => Padding(
      padding: const EdgeInsetsDirectional.fromSTEB(4, 18, 4, 8),
      child: Text(label, style: text.titleMedium?.copyWith(color: colors.onSurfaceVariant)),
    );

    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 4, 16, 112),
      children: [
        if (events.isNotEmpty) ...[
          header(t.events),
          for (final e in events)
            Padding(
              key: Key('item-${e.id}'),
              padding: const EdgeInsets.only(bottom: 10),
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  SizedBox(
                    width: 76,
                    child: Padding(
                      padding: const EdgeInsets.only(top: 14),
                      child: Text(
                        _when(e) == null ? t.noDate : dayLabel(context, _when(e)!),
                        style: text.labelLarge?.copyWith(color: colors.onSurfaceVariant),
                      ),
                    ),
                  ),
                  Expanded(
                    child: Container(
                      padding: const EdgeInsetsDirectional.fromSTEB(14, 12, 4, 12),
                      decoration: BoxDecoration(color: colors.surfaceContainer, borderRadius: r),
                      child: Row(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Expanded(
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              spacing: 3,
                              children: [
                                if (_when(e) case final at? when timeLabel(context, at) != null)
                                  Text(
                                    timeLabel(context, at)!,
                                    style: text.labelLarge?.copyWith(
                                      color: colors.primary,
                                      fontWeight: FontWeight.w600,
                                    ),
                                  ),
                                Text(e.text, style: text.bodyLarge),
                                Text(
                                  actions.byLine(e),
                                  style: text.bodySmall?.copyWith(color: colors.onSurfaceVariant),
                                ),
                              ],
                            ),
                          ),
                          ?actions.delete(e),
                        ],
                      ),
                    ),
                  ),
                ],
              ),
            ),
        ],
        if (shopping.isNotEmpty) ...[
          header(t.shopping),
          // A Material, not a coloured box, so the rows' tap ripple shows on the card.
          Material(
            color: colors.surfaceContainer,
            borderRadius: r,
            clipBehavior: Clip.antiAlias,
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Padding(
                  padding: const EdgeInsetsDirectional.fromSTEB(16, 14, 16, 4),
                  child: Text(
                    t.boughtOf(shopping.length - BoardRules.remaining(shopping), shopping.length),
                    style: text.labelLarge?.copyWith(color: colors.onSurfaceVariant),
                  ),
                ),
                for (final item in shopping)
                  CheckboxListTile(
                    key: Key('item-${item.id}'),
                    value: item.done,
                    controlAffinity: ListTileControlAffinity.leading,
                    onChanged: (v) => actions.setDone(item, v ?? false),
                    title: Text(
                      item.text,
                      style: item.done ? const TextStyle(decoration: TextDecoration.lineThrough) : null,
                    ),
                    subtitle: Text(actions.byLine(item)),
                    secondary: actions.delete(item),
                  ),
              ],
            ),
          ),
        ],
        if (notes.isNotEmpty) ...[
          header(t.notes),
          for (final n in notes)
            Container(
              key: Key('item-${n.id}'),
              margin: const EdgeInsets.only(bottom: 10),
              padding: const EdgeInsetsDirectional.fromSTEB(16, 12, 4, 12),
              decoration: BoxDecoration(color: colors.surfaceContainer, borderRadius: r),
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      spacing: 4,
                      children: [
                        Text(
                          n.text,
                          style: TextStyle(fontFamily: StyleExtras.of(context).noteFont, fontSize: 19, height: 1.4),
                        ),
                        Text(actions.byLine(n), style: text.bodySmall?.copyWith(color: colors.onSurfaceVariant)),
                      ],
                    ),
                  ),
                  ?actions.delete(n),
                ],
              ),
            ),
        ],
      ],
    );
  }
}

// ---------------------------------------------------------------------------------------------
// Circle: bright and playful. Filter chips on top and a grid of coloured cards; the shopping
// list is one big card with a progress bar.
// ---------------------------------------------------------------------------------------------

class CircleBoard extends StatefulWidget {
  const CircleBoard({super.key, required this.all, required this.actions});

  final List<BoardItem> all;
  final BoardActions actions;

  @override
  State<CircleBoard> createState() => _CircleBoardState();
}

class _CircleBoardState extends State<CircleBoard> {
  /// null shows everything.
  BoardKind? _filter;

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    final colors = Theme.of(context).colorScheme;
    final shopping = BoardRules.section(widget.all, BoardKind.shopping);
    final events = BoardRules.section(widget.all, BoardKind.event);
    final notes = BoardRules.section(widget.all, BoardKind.note);
    bool show(BoardKind k) => _filter == null || _filter == k;

    final chips = <(BoardKind?, String)>[
      (null, t.filterAll),
      (BoardKind.shopping, t.shopping),
      (BoardKind.event, t.events),
      (BoardKind.note, t.notes),
    ];

    return Column(
      // The chips start at the edge like the cards (right side in Arabic).
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        SingleChildScrollView(
          scrollDirection: Axis.horizontal,
          padding: const EdgeInsets.fromLTRB(16, 4, 16, 12),
          child: Row(
            spacing: 8,
            children: [
              for (final (kind, label) in chips)
                ChoiceChip(
                  label: Text(label),
                  selected: _filter == kind,
                  showCheckmark: false,
                  onSelected: (_) => setState(() => _filter = kind),
                  shape: const StadiumBorder(),
                  selectedColor: colors.onSurface,
                  labelStyle: TextStyle(
                    fontWeight: FontWeight.w600,
                    color: _filter == kind ? colors.surface : colors.onSurface,
                  ),
                  backgroundColor: colors.surfaceContainerHighest,
                  side: BorderSide.none,
                ),
            ],
          ),
        ),
        Expanded(
          child: widget.all.isEmpty
              ? const _Empty()
              : LayoutBuilder(
                  builder: (context, box) {
                    const gap = 12.0;
                    final half = (box.maxWidth - 16 * 2 - gap) / 2;
                    return SingleChildScrollView(
                      padding: const EdgeInsets.fromLTRB(16, 0, 16, 112),
                      // Full width, so the cards start at the edge even when there is only one.
                      child: SizedBox(
                        width: box.maxWidth - 32,
                        child: Wrap(
                          spacing: gap,
                          runSpacing: gap,
                          children: [
                            if (show(BoardKind.shopping) && shopping.isNotEmpty)
                              SizedBox(width: box.maxWidth - 32, child: _shoppingCard(context, shopping)),
                            if (show(BoardKind.event))
                              for (final e in events)
                                SizedBox(
                                  width: half,
                                  child: _card(
                                    context,
                                    e,
                                    colors.secondaryContainer,
                                    colors.onSecondaryContainer,
                                    Icons.event_outlined,
                                    title: _eventTitle(context, e),
                                  ),
                                ),
                            if (show(BoardKind.note))
                              for (final n in notes)
                                SizedBox(
                                  width: half,
                                  child: _card(
                                    context,
                                    n,
                                    colors.primaryContainer,
                                    colors.onPrimaryContainer,
                                    Icons.sticky_note_2_outlined,
                                  ),
                                ),
                          ],
                        ),
                      ),
                    );
                  },
                ),
        ),
      ],
    );
  }

  String _eventTitle(BuildContext context, BoardItem e) {
    final at = _when(e);
    if (at == null) return AppLocalizations.of(context)!.noDate;
    final time = timeLabel(context, at);
    return time == null ? dayLabel(context, at) : '${dayLabel(context, at)} · $time';
  }

  Widget _card(BuildContext context, BoardItem item, Color bg, Color fg, IconData icon, {String? title}) {
    final text = Theme.of(context).textTheme;
    return Container(
      key: Key('item-${item.id}'),
      constraints: const BoxConstraints(minHeight: 132),
      padding: const EdgeInsetsDirectional.fromSTEB(16, 14, 4, 14),
      decoration: BoxDecoration(color: bg, borderRadius: BorderRadius.circular(StyleExtras.of(context).corner)),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        spacing: 6,
        children: [
          Row(
            children: [
              Icon(icon, color: fg),
              const Spacer(),
              ?widget.actions.delete(item, color: fg),
            ],
          ),
          if (title != null)
            Text(
              title,
              style: text.titleSmall?.copyWith(color: fg, fontWeight: FontWeight.w700),
            ),
          Padding(
            padding: const EdgeInsetsDirectional.only(end: 12),
            child: Text(item.text, style: text.bodyLarge?.copyWith(color: fg)),
          ),
          Padding(
            padding: const EdgeInsetsDirectional.only(end: 12),
            child: Text(
              widget.actions.byLine(item),
              style: text.bodySmall?.copyWith(color: fg.withValues(alpha: 0.75)),
            ),
          ),
        ],
      ),
    );
  }

  Widget _shoppingCard(BuildContext context, List<BoardItem> items) {
    final t = AppLocalizations.of(context)!;
    final colors = Theme.of(context).colorScheme;
    final text = Theme.of(context).textTheme;
    final fg = colors.onTertiaryContainer;
    final bought = items.length - BoardRules.remaining(items);
    return Container(
      padding: const EdgeInsets.fromLTRB(16, 14, 8, 16),
      decoration: BoxDecoration(
        color: colors.tertiaryContainer,
        borderRadius: BorderRadius.circular(StyleExtras.of(context).corner),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            spacing: 8,
            children: [
              Icon(Icons.shopping_cart_outlined, color: fg),
              Text(
                t.shopping,
                style: text.titleMedium?.copyWith(color: fg, fontWeight: FontWeight.w700),
              ),
            ],
          ),
          const SizedBox(height: 4),
          for (final item in items)
            InkWell(
              key: Key('item-${item.id}'),
              borderRadius: BorderRadius.circular(12),
              onTap: () => widget.actions.setDone(item, !item.done),
              child: Row(
                children: [
                  Checkbox(value: item.done, onChanged: (v) => widget.actions.setDone(item, v ?? false)),
                  Expanded(
                    child: Text(
                      item.text,
                      style: text.bodyLarge?.copyWith(
                        color: fg,
                        decoration: item.done ? TextDecoration.lineThrough : null,
                      ),
                    ),
                  ),
                  ?widget.actions.delete(item, color: fg),
                ],
              ),
            ),
          const SizedBox(height: 8),
          Padding(
            padding: const EdgeInsetsDirectional.only(end: 8),
            child: ClipRRect(
              borderRadius: BorderRadius.circular(6),
              child: LinearProgressIndicator(
                value: items.isEmpty ? 0 : bought / items.length,
                minHeight: 10,
                color: fg,
                backgroundColor: fg.withValues(alpha: 0.15),
              ),
            ),
          ),
          const SizedBox(height: 6),
          Text(t.boughtOf(bought, items.length), style: text.labelMedium?.copyWith(color: fg)),
        ],
      ),
    );
  }
}

// ---------------------------------------------------------------------------------------------
// Ink: a quiet list on paper. Small mono section labels, hairline rows, square boxes for what
// to buy, and who added it on the side.
// ---------------------------------------------------------------------------------------------

class InkBoard extends StatelessWidget {
  const InkBoard({super.key, required this.all, required this.actions, required this.userId});

  final List<BoardItem> all;
  final BoardActions actions;
  final String userId;

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    if (all.isEmpty) return const _Empty();
    final sections = [
      (t.shopping, BoardRules.section(all, BoardKind.shopping)),
      (t.events, BoardRules.section(all, BoardKind.event)),
      (t.notes, BoardRules.section(all, BoardKind.note)),
    ];
    return ListView(
      padding: const EdgeInsets.fromLTRB(20, 0, 8, 112),
      children: [
        for (final (label, items) in sections)
          if (items.isNotEmpty) ...[_label(context, label), for (final item in items) _row(context, item)],
      ],
    );
  }

  Widget _label(BuildContext context, String label) {
    final colors = Theme.of(context).colorScheme;
    return Padding(
      padding: const EdgeInsets.fromLTRB(0, 20, 12, 4),
      child: Text(
        label.toUpperCase(),
        style: Theme.of(context).textTheme.labelSmall
            ?.copyWith(letterSpacing: 1.2, fontSize: 12, color: colors.onSurfaceVariant),
      ),
    );
  }

  Widget _row(BuildContext context, BoardItem item) {
    final colors = Theme.of(context).colorScheme;
    final text = Theme.of(context).textTheme;
    final shop = item.kind == BoardKind.shopping;
    final done = shop && item.done;
    final at = _when(item);
    final side = item.kind == BoardKind.event
        ? (at == null
              ? AppLocalizations.of(context)!.noDate
              : [dayLabel(context, at), ?timeLabel(context, at)].join(' '))
        : (item.createdBy == userId ? AppLocalizations.of(context)!.you : item.createdByName);

    final box = Container(
      width: 20,
      height: 20,
      decoration: BoxDecoration(
        color: done ? colors.onSurface : Colors.transparent,
        border: Border.all(color: colors.onSurface, width: 1.5),
        borderRadius: BorderRadius.circular(5),
      ),
      child: done ? Icon(Icons.check, size: 14, color: colors.surface) : null,
    );

    final row = Container(
      constraints: const BoxConstraints(minHeight: 52),
      padding: const EdgeInsetsDirectional.only(end: 4),
      decoration: BoxDecoration(
        border: Border(bottom: BorderSide(color: colors.outlineVariant)),
      ),
      child: Row(
        spacing: 12,
        children: [
          if (shop)
            box
          else
            Container(width: 6, height: 6, margin: const EdgeInsets.symmetric(horizontal: 7), color: colors.primary),
          Expanded(
            child: Padding(
              padding: const EdgeInsets.symmetric(vertical: 12),
              child: Text(
                item.text,
                style: text.bodyLarge?.copyWith(
                  color: done ? colors.onSurfaceVariant : colors.onSurface,
                  decoration: done ? TextDecoration.lineThrough : null,
                ),
              ),
            ),
          ),
          Text(side, style: text.labelSmall?.copyWith(fontSize: 13, color: colors.onSurfaceVariant)),
          ?actions.delete(item),
        ],
      ),
    );

    if (!shop) return KeyedSubtree(key: Key('item-${item.id}'), child: row);
    return Semantics(
      key: Key('item-${item.id}'),
      checked: item.done,
      child: InkWell(onTap: () => actions.setDone(item, !item.done), child: row),
    );
  }
}
