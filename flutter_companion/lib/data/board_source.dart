import 'package:cloud_firestore/cloud_firestore.dart';

import 'board_models.dart';

/// What the board screen needs. The app uses [FirestoreBoardSource]; widget tests use a fake.
abstract class BoardSource {
  /// Every item shared with [userId], live.
  Stream<List<BoardItem>> items(String userId);

  /// Saves a new item; the id in [item] is ignored.
  Future<void> add(BoardItem item);

  Future<void> setDone(String id, bool done);

  Future<void> remove(String id);
}

/// board/{id} in the same Firestore project as the Android app.
class FirestoreBoardSource implements BoardSource {
  FirestoreBoardSource({FirebaseFirestore? firestore})
      : _db = firestore ?? FirebaseFirestore.instance;

  final FirebaseFirestore _db;

  CollectionReference<Map<String, dynamic>> get _board => _db.collection('board');

  @override
  Stream<List<BoardItem>> items(String userId) => _board
      .where('members', arrayContains: userId) // the security rules only allow members
      .snapshots()
      .map((s) => s.docs.map((d) => BoardItem.fromMap(d.id, d.data())).toList());

  @override
  Future<void> add(BoardItem item) => _board.add(item.toMap());

  @override
  Future<void> setDone(String id, bool done) => _board.doc(id).update({'done': done});

  @override
  Future<void> remove(String id) => _board.doc(id).delete();
}
