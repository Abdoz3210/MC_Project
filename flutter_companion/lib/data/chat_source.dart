import 'package:cloud_firestore/cloud_firestore.dart';

import 'chat_models.dart';

/// What the screens need. The app uses [FirestoreChatSource]; widget tests use a fake.
abstract class ChatSource {
  /// Conversations of [userId], newest activity first. Emits again on every change.
  Stream<List<ConversationSummary>> conversations(String userId);

  /// Messages of one conversation, oldest first.
  Stream<List<ChatMessage>> messages(String conversationId);
}

/// Reads the same Firestore data as the Android app (see FirestoreSync.kt):
/// conversations/{id} with members, memberNames, lastMessageText, lastMessageAt,
/// and conversations/{id}/messages/{id} with senderId, body, createdAt.
class FirestoreChatSource implements ChatSource {
  FirestoreChatSource({FirebaseFirestore? firestore})
      : _db = firestore ?? FirebaseFirestore.instance;

  final FirebaseFirestore _db;

  @override
  Stream<List<ConversationSummary>> conversations(String userId) {
    return _db
        .collection('conversations')
        .where('members', arrayContains: userId) // the security rules only allow members
        .snapshots()
        .map((snapshot) {
      final list = snapshot.docs.map((doc) => _toSummary(doc, userId)).toList();
      // Sorted here, like Android does, so no extra Firestore index is needed.
      list.sort((a, b) => b.lastMessageAt.compareTo(a.lastMessageAt));
      return list;
    });
  }

  @override
  Stream<List<ChatMessage>> messages(String conversationId) {
    return _db
        .collection('conversations')
        .doc(conversationId)
        .collection('messages')
        .snapshots()
        .map((snapshot) {
      final list = snapshot.docs.map(_toMessage).toList();
      list.sort((a, b) => a.createdAt.compareTo(b.createdAt));
      return list;
    });
  }

  /// The title is the OTHER member's name, the same rule as the Android app.
  ConversationSummary _toSummary(DocumentSnapshot<Map<String, dynamic>> doc, String userId) {
    final data = doc.data() ?? const {};
    final members = List<String>.from(data['members'] ?? const []);
    final names = Map<String, dynamic>.from(data['memberNames'] ?? const {});
    final otherId = members.firstWhere((m) => m != userId, orElse: () => '');
    final isGroup = data['isGroup'] == true;
    // A group shows its own name, a direct chat the other person's (same as Android).
    final title = isGroup ? (data['name'] as String?) ?? '' : (names[otherId] as String?) ?? '';
    return ConversationSummary(
      id: doc.id,
      title: title.isEmpty ? 'Chat' : title,
      lastMessageText: (data['lastMessageText'] as String?) ?? '',
      lastMessageAt: (data['lastMessageAt'] as num?)?.toInt() ?? 0,
      members: members,
      myName: (names[userId] as String?) ?? '',
      isGroup: isGroup,
      memberNames: names.map((k, v) => MapEntry(k, '$v')),
    );
  }

  ChatMessage _toMessage(QueryDocumentSnapshot<Map<String, dynamic>> doc) {
    final data = doc.data();
    return ChatMessage(
      id: doc.id,
      senderId: (data['senderId'] as String?) ?? '',
      body: (data['body'] as String?) ?? '',
      createdAt: (data['createdAt'] as num?)?.toInt() ?? 0,
      isNotice: data['event'] is Map,
    );
  }
}
