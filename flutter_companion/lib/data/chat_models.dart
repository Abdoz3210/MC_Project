/// One conversation in the list (same fields the Android app shows).
class ConversationSummary {
  const ConversationSummary({
    required this.id,
    required this.title,
    required this.lastMessageText,
    required this.lastMessageAt,
    this.members = const [],
    this.myName = '',
  });

  final String id;
  final String title;

  /// Everyone in the chat; a board item shared "with this chat" is visible to them.
  final List<String> members;

  /// The signed-in user's own name in this chat (shown as "added by").
  final String myName;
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
  });

  final String id;
  final String senderId;
  final String body;
  final int createdAt;
}
