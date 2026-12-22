import 'package:material_ui/material_ui.dart';

import '../data/chat_models.dart';
import '../l10n/app_localizations.dart';
import '../data/chat_source.dart';

/// The messages of one conversation, live and read-only.
class MessagesScreen extends StatelessWidget {
  const MessagesScreen({
    super.key,
    required this.conversation,
    required this.userId,
    required this.source,
  });

  final ConversationSummary conversation;
  final String userId;
  final ChatSource source;

  @override
  Widget build(BuildContext context) {
    final colors = Theme.of(context).colorScheme;
    final t = AppLocalizations.of(context)!;
    return Scaffold(
      appBar: AppBar(title: Text(conversation.title)),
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
                    child: Text(m.body,
                        textAlign: TextAlign.center,
                        style: Theme.of(context).textTheme.labelMedium?.copyWith(color: colors.onSecondaryContainer)),
                  ),
                );
              }
              final mine = m.senderId == userId;
              final sender = conversation.isGroup && !mine ? conversation.memberNames[m.senderId] : null;
              return Align(
                // "start/end" instead of left/right, so Arabic (RTL) mirrors correctly.
                alignment: mine ? AlignmentDirectional.centerEnd : AlignmentDirectional.centerStart,
                child: Container(
                  margin: const EdgeInsetsDirectional.symmetric(horizontal: 12, vertical: 4),
                  padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
                  decoration: BoxDecoration(
                    color: mine ? colors.primaryContainer : colors.surfaceContainerHighest,
                    borderRadius: BorderRadius.circular(16),
                  ),
                  child: sender == null
                      ? Text(m.body)
                      : Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            // Groups only: who wrote it.
                            Text(sender,
                                style: Theme.of(context).textTheme.labelMedium?.copyWith(color: colors.primary)),
                            Text(m.body),
                          ],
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
