import 'dart:async';

import 'package:flutter/services.dart';

/// Text shared into the app; [conversationId] is set when it came from La Familia.
class SharedText {
  const SharedText(this.text, {this.conversationId});

  final String text;
  final String? conversationId;
}

/// Where shared text arrives. The app uses [PlatformShareInbox]; tests use a fake.
abstract class ShareInbox {
  /// The share that opened the app, if any (returned only once).
  Future<SharedText?> initial();

  /// Shares that arrive while the app is already open.
  Stream<SharedText> get shares;
}

/// Talks to MainActivity.kt over the "lafamilia/share" method channel.
class PlatformShareInbox implements ShareInbox {
  PlatformShareInbox() {
    _channel.setMethodCallHandler((call) async {
      final shared = _parse(call.arguments);
      if (call.method == 'share' && shared != null) _shares.add(shared);
    });
  }

  static const _channel = MethodChannel('lafamilia/share');
  final _shares = StreamController<SharedText>.broadcast();

  @override
  Stream<SharedText> get shares => _shares.stream;

  @override
  Future<SharedText?> initial() async {
    try {
      return _parse(await _channel.invokeMethod<Object?>('initial'));
    } on MissingPluginException {
      return null; // no Android side (for example on the web)
    }
  }

  static SharedText? _parse(Object? args) {
    if (args is! Map) return null;
    final text = args['text'];
    if (text is! String || text.trim().isEmpty) return null;
    final id = args['conversationId'];
    return SharedText(text, conversationId: id is String && id.isNotEmpty ? id : null);
  }
}
