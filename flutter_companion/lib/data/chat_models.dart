/// One conversation in the list (same fields the Android app shows).
class ConversationSummary {
  const ConversationSummary({
    required this.id,
    required this.title,
    required this.lastMessageText,
    required this.lastMessageAt,
  });

  final String id;
  final String title;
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
