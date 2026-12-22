import 'package:firebase_auth/firebase_auth.dart';
import 'package:material_ui/material_ui.dart';

import '../l10n/app_localizations.dart';
import '../widgets/board_logo.dart';

/// Sign in with the same email and password as in the Android app.
class LoginScreen extends StatefulWidget {
  const LoginScreen({super.key, this.onSignIn});

  /// Replaced in widget tests; by default signs in with Firebase Authentication.
  final Future<void> Function(String email, String password)? onSignIn;

  @override
  State<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends State<LoginScreen> {
  final _email = TextEditingController();
  final _password = TextEditingController();
  bool _loading = false;
  String? _error;

  @override
  void dispose() {
    _email.dispose();
    _password.dispose();
    super.dispose();
  }

  Future<void> _signIn() async {
    final t = AppLocalizations.of(context)!;
    final email = _email.text.trim();
    final password = _password.text;
    if (email.isEmpty || password.isEmpty) {
      setState(() => _error = t.emptyFields);
      return;
    }
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final signIn =
          widget.onSignIn ?? (e, p) => FirebaseAuth.instance.signInWithEmailAndPassword(email: e, password: p);
      await signIn(email, password);
      // No navigation here: main.dart listens to the sign-in state and swaps the screen.
    } catch (e) {
      setState(() => _error = t.signInFailed);
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    final theme = Theme.of(context);
    return Scaffold(
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(24),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                const Center(child: BoardLogo(size: 96)),
                const SizedBox(height: 16),
                Text(
                  t.appTitle,
                  textAlign: TextAlign.center,
                  style: theme.textTheme.displaySmall?.copyWith(color: theme.colorScheme.primary),
                ),
                const SizedBox(height: 28),
                TextField(
                  key: const Key('email'),
                  controller: _email,
                  keyboardType: TextInputType.emailAddress,
                  decoration: InputDecoration(labelText: t.email),
                ),
                const SizedBox(height: 14),
                TextField(
                  key: const Key('password'),
                  controller: _password,
                  obscureText: true,
                  decoration: InputDecoration(labelText: t.password),
                ),
                const SizedBox(height: 24),
                FilledButton(
                  onPressed: _loading ? null : _signIn,
                  child: _loading
                      ? const SizedBox(height: 20, width: 20, child: CircularProgressIndicator(strokeWidth: 2))
                      : Text(t.signIn),
                ),
                if (_error != null) ...[
                  const SizedBox(height: 16),
                  Text(
                    _error!,
                    textAlign: TextAlign.center,
                    style: TextStyle(color: theme.colorScheme.error),
                  ),
                ],
              ],
            ),
          ),
        ),
      ),
    );
  }
}
