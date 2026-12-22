import 'package:material_ui/material_ui.dart';

import '../data/chat_models.dart';
import '../l10n/app_localizations.dart';
import '../data/chat_source.dart';
import 'messages_screen.dart';

/// The user's conversations, live from Firestore (read-only).
class ConversationsScreen extends StatelessWidget {
  const ConversationsScreen({super.key, required this.userId, required this.source, required this.onSignOut});

  final String userId;
  final ChatSource source;
  final VoidCallback onSignOut;

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    return Scaffold(
      appBar: AppBar(
        title: Text(t.conversations),
        actions: [IconButton(icon: const Icon(Icons.logout), tooltip: t.signOut, onPressed: onSignOut)],
      ),
      // StreamBuilder rebuilds every time Firestore sends new data, like collecting a Flow on Android.
      body: StreamBuilder<List<ConversationSummary>>(
        stream: source.conversations(userId),
        builder: (context, snapshot) {
          if (snapshot.hasError) {
            return Center(child: Text(t.loadFailed));
          }
          if (!snapshot.hasData) {
            return const Center(child: CircularProgressIndicator());
          }
          final conversations = snapshot.data!;
          if (conversations.isEmpty) {
            return Center(child: Text(t.noConversations));
          }
          // Rounded cards on the sand background, like the chat list in La Familia.
          return ListView.builder(
            padding: const EdgeInsets.symmetric(vertical: 8),
            itemCount: conversations.length,
            itemBuilder: (context, i) {
              final c = conversations[i];
              return Card(
                clipBehavior: Clip.antiAlias,
                child: ListTile(
                  contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 6),
                  leading: CircleAvatar(
                    child: c.isGroup ? const Icon(Icons.group) : Text(c.title.isEmpty ? '?' : c.title[0].toUpperCase()),
                  ),
                  title: Text(c.title),
                  subtitle: Text(c.lastMessageText, maxLines: 1, overflow: TextOverflow.ellipsis),
                  onTap: () => Navigator.of(context).push(
                    MaterialPageRoute(
                      builder: (_) => MessagesScreen(conversation: c, userId: userId, source: source),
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
