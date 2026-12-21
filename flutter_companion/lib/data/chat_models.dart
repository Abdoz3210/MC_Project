/// One conversation in the list (same fields the Android app shows).
class ConversationSummary {
  const ConversationSummary({
    required this.id,
    required this.title,
    required this.lastMessageText,
    required this.lastMessageAt,
    this.members = const [],
    this.myName = '',
    this.isGroup = false,
    this.memberNames = const {},
  });

  final String id;
  final String title;

  /// Everyone in the chat; a board item shared "with this chat" is visible to them.
  final List<String> members;

  /// The signed-in user's own name in this chat (shown as "added by").
  final String myName;

  /// A group chat has its own name; its messages show who wrote them.
  final bool isGroup;

  /// uid → name of everyone in the chat.
  final Map<String, String> memberNames;
  final String lastMessageText;

  /// Milliseconds since 1970, like `lastMessageAt` in Firestore.
  final int lastMessageAt;
}

/// One message in a conversation.
class ChatMessage {
  const ChatMessage({
    required this.id,
    required this.senderId,
    required this.body,
    required this.createdAt,
    this.isNotice = false,
  });

  final String id;
  final String senderId;
  final String body;
  final int createdAt;

  /// A group notice such as "Abdo added Karim": shown as a centered line, not a bubble.
  final bool isNotice;
}
