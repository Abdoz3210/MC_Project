import 'package:firebase_auth/firebase_auth.dart';
import 'package:firebase_core/firebase_core.dart';
import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';

import 'data/board_source.dart';
import 'data/chat_source.dart';
import 'data/share_inbox.dart';
import 'firebase_options.dart';
import 'l10n/app_localizations.dart';
import 'screens/home_shell.dart';
import 'screens/login_screen.dart';
import 'theme.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  // Draw behind the system bars so the bottom bar's colour reaches the edge of the screen.
  SystemChrome.setEnabledSystemUIMode(SystemUiMode.edgeToEdge);
  SystemChrome.setSystemUIOverlayStyle(
    const SystemUiOverlayStyle(
      systemNavigationBarColor: Colors.transparent,
      systemNavigationBarContrastEnforced: false,
    ),
  );
  // Same Firebase project as the Android app (firebase_options.dart comes from `flutterfire configure`).
  await Firebase.initializeApp(options: DefaultFirebaseOptions.currentPlatform);
  runApp(LaFamiliaApp(shares: PlatformShareInbox()));
}

class LaFamiliaApp extends StatelessWidget {
  const LaFamiliaApp({super.key, required this.shares});

  /// Text shared from La Familia ("Add to family board") or other apps.
  final ShareInbox shares;

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      onGenerateTitle: (context) => AppLocalizations.of(context)!.appTitle,
      debugShowCheckedModeBanner: false,
      // La Familia colours; light or dark follows the phone's setting.
      theme: lightTheme,
      darkTheme: darkTheme,
      themeMode: ThemeMode.system,
      // English and Arabic. Arabic switches the whole layout to right-to-left automatically.
      localizationsDelegates: [
        AppLocalizations.delegate,
        ...GlobalMaterialLocalizations.delegates, // Material, Cupertino and widgets texts (from material_ui)
      ],
      supportedLocales: AppLocalizations.supportedLocales,
      // Signed in → board and chats, signed out → login. Same idea as the persistent session on Android.
      home: StreamBuilder<User?>(
        stream: FirebaseAuth.instance.authStateChanges(),
        builder: (context, snapshot) {
          final user = snapshot.data;
          if (user == null) return const LoginScreen();
          return HomeShell(
            userId: user.uid,
            chats: FirestoreChatSource(),
            board: FirestoreBoardSource(),
            shares: shares,
            onSignOut: () => FirebaseAuth.instance.signOut(),
          );
        },
      ),
    );
  }
}
