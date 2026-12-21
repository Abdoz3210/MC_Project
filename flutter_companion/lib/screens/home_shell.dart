import 'dart:async';

import 'package:material_ui/material_ui.dart';

import '../data/board_source.dart';
import '../data/chat_source.dart';
import '../data/share_inbox.dart';
import '../l10n/app_localizations.dart';
import 'board_screen.dart';
import 'conversations_screen.dart';

/// Two tabs: the family board (main) and the read-only chats.
/// Text shared into the app switches to the board and opens "Add to board".
class HomeShell extends StatefulWidget {
  const HomeShell({
    super.key,
    required this.userId,
    required this.chats,
    required this.board,
    required this.shares,
    required this.onSignOut,
  });

  final String userId;
  final ChatSource chats;
  final BoardSource board;
  final ShareInbox shares;
  final VoidCallback onSignOut;

  @override
  State<HomeShell> createState() => _HomeShellState();
}

class _HomeShellState extends State<HomeShell> {
  final _boardKey = GlobalKey<BoardScreenState>();
  StreamSubscription<SharedText>? _sub;
  int _tab = 0;

  @override
  void initState() {
    super.initState();
    _sub = widget.shares.shares.listen(_onShare);
    widget.shares.initial().then((shared) {
      if (shared != null) _onShare(shared);
    });
  }

  @override
  void dispose() {
    _sub?.cancel();
    super.dispose();
  }

  void _onShare(SharedText shared) {
    if (!mounted) return;
    setState(() => _tab = 0);
    // Wait one frame so the board (and its chat list) is on screen first.
    WidgetsBinding.instance.addPostFrameCallback((_) {
      _boardKey.currentState?.openAdd(text: shared.text, conversationId: shared.conversationId);
    });
  }

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    return Scaffold(
      body: IndexedStack(
        index: _tab,
        children: [
          BoardScreen(key: _boardKey, userId: widget.userId, board: widget.board, chats: widget.chats),
          ConversationsScreen(userId: widget.userId, source: widget.chats, onSignOut: widget.onSignOut),
        ],
      ),
      bottomNavigationBar: NavigationBar(
        selectedIndex: _tab,
        onDestinationSelected: (i) => setState(() => _tab = i),
        destinations: [
          NavigationDestination(
            icon: const Icon(Icons.dashboard_outlined),
            selectedIcon: const Icon(Icons.dashboard),
            label: t.board,
          ),
          NavigationDestination(
            icon: const Icon(Icons.chat_bubble_outline),
            selectedIcon: const Icon(Icons.chat_bubble),
            label: t.conversations,
          ),
        ],
      ),
    );
  }
}
