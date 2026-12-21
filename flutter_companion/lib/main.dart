import 'package:firebase_auth/firebase_auth.dart';
import 'package:firebase_core/firebase_core.dart';
import 'package:material_ui/material_ui.dart';

import 'data/chat_source.dart';
import 'firebase_options.dart';
import 'screens/conversations_screen.dart';
import 'screens/login_screen.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  // Same Firebase project as the Android app (firebase_options.dart comes from `flutterfire configure`).
  await Firebase.initializeApp(options: DefaultFirebaseOptions.currentPlatform);
  runApp(const LaFamiliaApp());
}

class LaFamiliaApp extends StatelessWidget {
  const LaFamiliaApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'La Familia',
      debugShowCheckedModeBanner: false,
      // Signed in → conversations, signed out → login. Same idea as the persistent session on Android.
      home: StreamBuilder<User?>(
        stream: FirebaseAuth.instance.authStateChanges(),
        builder: (context, snapshot) {
          final user = snapshot.data;
          if (user == null) return const LoginScreen();
          return ConversationsScreen(
            userId: user.uid,
            source: FirestoreChatSource(),
            onSignOut: () => FirebaseAuth.instance.signOut(),
          );
        },
      ),
    );
  }
}
