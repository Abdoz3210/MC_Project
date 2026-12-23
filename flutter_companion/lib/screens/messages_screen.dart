import 'package:intl/intl.dart';
import 'package:material_ui/material_ui.dart';

import '../data/chat_models.dart';
import '../l10n/app_localizations.dart';
import '../data/chat_source.dart';
import '../widgets/chat_avatar.dart';

/// The messages of one conversation, live and read-only.
class MessagesScreen extends StatelessWidget {
  const MessagesScreen({super.key, required this.conversation, required this.userId, required this.source});

  final ConversationSummary conversation;
  final String userId;
  final ChatSource source;

  @override
  Widget build(BuildContext context) {
    final colors = Theme.of(context).colorScheme;
    final t = AppLocalizations.of(context)!;
    return Scaffold(
      appBar: AppBar(
        backgroundColor: colors.surfaceContainerLow,
        titleSpacing: 0,
        title: Row(
          children: [
            ChatAvatar(title: conversation.title, isGroup: conversation.isGroup, size: 40),
            const SizedBox(width: 12),
            Expanded(
              child: Text(
                conversation.title,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.w600),
              ),
            ),
          ],
        ),
      ),
      body: StreamBuilder<List<ChatMessage>>(
        stream: source.messages(conversation.id),
        builder: (context, snapshot) {
          if (!snapshot.hasData) return const Center(child: CircularProgressIndicator());
          final messages = snapshot.data!;
          if (messages.isEmpty) return Center(child: Text(t.noMessages));
          return ListView.builder(
            padding: const EdgeInsets.symmetric(vertical: 8),
            itemCount: messages.length,
            itemBuilder: (context, i) {
              final m = messages[i];
              if (m.isNotice) {
                return Center(
                  child: Container(
                    margin: const EdgeInsets.symmetric(horizontal: 24, vertical: 6),
                    padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
                    decoration: BoxDecoration(
                      color: colors.secondaryContainer,
                      borderRadius: BorderRadius.circular(12),
                    ),
                    child: Text(
                      m.body,
                      textAlign: TextAlign.center,
                      style: Theme.of(context).textTheme.labelMedium?.copyWith(color: colors.onSecondaryContainer),
                    ),
                  ),
                );
              }
              final mine = m.senderId == userId;
              final sender = conversation.isGroup && !mine ? conversation.memberNames[m.senderId] : null;
              final time = _messageTime(context, m.createdAt);
              const round = Radius.circular(18);
              const tail = Radius.circular(4);
              return Align(
                // "start/end" instead of left/right, so Arabic (RTL) mirrors correctly.
                alignment: mine ? AlignmentDirectional.centerEnd : AlignmentDirectional.centerStart,
                child: ConstrainedBox(
                  // Same width limit as the bubbles in La Familia.
                  constraints: const BoxConstraints(maxWidth: 300),
                  child: Container(
                    margin: const EdgeInsetsDirectional.symmetric(horizontal: 12, vertical: 4),
                    padding: const EdgeInsets.fromLTRB(14, 8, 14, 6),
                    decoration: BoxDecoration(
                      color: mine ? colors.primaryContainer : colors.surfaceContainerLow,
                      // A small corner on the sender's side, like a speech bubble's tail.
                      borderRadius: BorderRadiusDirectional.only(
                        topStart: round,
                        topEnd: round,
                        bottomStart: mine ? round : tail,
                        bottomEnd: mine ? tail : round,
                      ),
                    ),
                    // As wide as the text (not the full limit), with the time on the end side.
                    child: IntrinsicWidth(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          // Groups only: who wrote it.
                          if (sender != null)
                            Text(
                              sender,
                              style: Theme.of(context).textTheme.labelMedium?.copyWith(color: colors.primary),
                            ),
                          Text(m.body),
                          Align(
                            alignment: AlignmentDirectional.centerEnd,
                            child: Text(
                              time,
                              style: Theme.of(context).textTheme.labelSmall?.copyWith(color: colors.onSurfaceVariant),
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                ),
              );
            },
          );
        },
      ),
    );
  }
}

/// Time of day for today's messages, the day and month for older ones (as La Familia shows them).
String _messageTime(BuildContext context, int createdAt) {
  final sent = DateTime.fromMillisecondsSinceEpoch(createdAt);
  final now = DateTime.now();
  if (sent.year == now.year && sent.month == now.month && sent.day == now.day) {
    return MaterialLocalizations.of(context).formatTimeOfDay(TimeOfDay.fromDateTime(sent));
  }
  return DateFormat('d MMM', Localizations.localeOf(context).toLanguageTag()).format(sent);
}
