import 'package:firebase_auth/firebase_auth.dart';
import 'package:firebase_core/firebase_core.dart';
import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';

import 'data/app_icon.dart';
import 'data/auth_service.dart';
import 'data/board_source.dart';
import 'data/chat_source.dart';
import 'data/share_inbox.dart';
import 'data/style_settings.dart';
import 'firebase_options.dart';
import 'l10n/app_localizations.dart';
import 'screens/finish_profile_screen.dart';
import 'screens/home_shell.dart';
import 'screens/login_screen.dart';
import 'theme.dart';
import 'widgets/style_sheet.dart';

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
  final style = await StyleSettings.load();
  // The home-screen icon follows the saved style, now and whenever it changes.
  AppIcon.set(style.style);
  var shown = style.style;
  style.addListener(() {
    if (style.style == shown) return;
    shown = style.style;
    AppIcon.set(shown);
  });
  runApp(LaFamiliaApp(shares: PlatformShareInbox(), style: style));
}

class LaFamiliaApp extends StatelessWidget {
  const LaFamiliaApp({super.key, required this.shares, required this.style});

  /// Text shared from La Familia ("Add to family board") or other apps.
  final ShareInbox shares;

  /// The saved style and light/dark choice; the whole app rebuilds when it changes.
  final StyleSettings style;

  @override
  Widget build(BuildContext context) {
    return StyleScope(
      settings: style,
      child: ListenableBuilder(listenable: style, builder: (context, _) => _app()),
    );
  }

  Widget _app() {
    return MaterialApp(
      onGenerateTitle: (context) => AppLocalizations.of(context)!.appTitle,
      debugShowCheckedModeBanner: false,
      // The picked style (La Familia's styles), light or dark as chosen; by default it follows the phone.
      theme: buildTheme(style.style, Brightness.light),
      darkTheme: buildTheme(style.style, Brightness.dark),
      themeMode: style.mode,
      // English and Arabic. Arabic switches the whole layout to right-to-left automatically.
      localizationsDelegates: [
        AppLocalizations.delegate,
        ...GlobalMaterialLocalizations.delegates, // Material, Cupertino and widgets texts (from material_ui)
      ],
      supportedLocales: AppLocalizations.supportedLocales,
      // Signed in → board and chats, signed out → login. Same idea as the persistent session on Android.
      home: StreamBuilder<User?>(
        // userChanges, not authStateChanges: it also fires when a new phone account gets its name.
        stream: FirebaseAuth.instance.userChanges(),
        builder: (context, snapshot) {
          final user = snapshot.data;
          if (user == null) return const LoginScreen();
          if (AuthService.needsName(user)) return const FinishProfileScreen();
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
