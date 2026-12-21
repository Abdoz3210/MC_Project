/// The three lists on the family board.
enum BoardKind { note, shopping, event }

/// One item on the family board. Stored in Firestore as board/{id}.
class BoardItem {
  const BoardItem({
    required this.id,
    required this.kind,
    required this.text,
    required this.members,
    required this.conversationId,
    required this.createdBy,
    required this.createdByName,
    required this.createdAt,
    this.done = false,
    this.eventAt,
  });

  final String id;
  final BoardKind kind;
  final String text;

  /// Who can see it: the members of the chat it was shared with (checked by the security rules).
  final List<String> members;
  final String conversationId;
  final String createdBy;
  final String createdByName;

  /// Milliseconds since 1970, like the Android app.
  final int createdAt;

  /// Shopping items are ticked off when bought.
  final bool done;

  /// Day of an event, if one was picked.
  final int? eventAt;

  BoardItem copyWith({bool? done}) => BoardItem(
        id: id,
        kind: kind,
        text: text,
        members: members,
        conversationId: conversationId,
        createdBy: createdBy,
        createdByName: createdByName,
        createdAt: createdAt,
        done: done ?? this.done,
        eventAt: eventAt,
      );

  Map<String, Object?> toMap() => {
        'kind': kind.name,
        'text': text,
        'members': members,
        'conversationId': conversationId,
        'createdBy': createdBy,
        'createdByName': createdByName,
        'createdAt': createdAt,
        'done': done,
        'eventAt': eventAt,
      };

  static BoardItem fromMap(String id, Map<String, dynamic> data) => BoardItem(
        id: id,
        kind: BoardKind.values.firstWhere(
          (k) => k.name == data['kind'],
          orElse: () => BoardKind.note,
        ),
        text: (data['text'] as String?) ?? '',
        members: List<String>.from(data['members'] ?? const []),
        conversationId: (data['conversationId'] as String?) ?? '',
        createdBy: (data['createdBy'] as String?) ?? '',
        createdByName: (data['createdByName'] as String?) ?? '',
        createdAt: (data['createdAt'] as num?)?.toInt() ?? 0,
        done: (data['done'] as bool?) ?? false,
        eventAt: (data['eventAt'] as num?)?.toInt(),
      );
}
