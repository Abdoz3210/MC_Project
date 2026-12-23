import 'package:firebase_auth/firebase_auth.dart';
import 'package:material_ui/material_ui.dart';

import '../data/auth_service.dart';
import '../l10n/app_localizations.dart';
import '../widgets/auth_parts.dart';
import '../widgets/board_logo.dart';
import 'phone_screen.dart';
import 'register_screen.dart';

/// Sign in with the same account as La Familia: email and password, Google, or a phone number.
class LoginScreen extends StatefulWidget {
  const LoginScreen({super.key, this.onSignIn, this.auth});

  /// Replaced in widget tests; by default signs in with Firebase Authentication.
  final Future<void> Function(String email, String password)? onSignIn;

  /// Replaced in widget tests; by default the real Firebase sign-in.
  final AuthService? auth;

  @override
  State<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends State<LoginScreen> {
  final _email = TextEditingController();
  final _password = TextEditingController();
  bool _loading = false;
  bool _googleBusy = false;
  bool _hidden = true;
  AuthFailure? _failure;

  AuthService get _auth => widget.auth ?? AuthService();

  @override
  void dispose() {
    _email.dispose();
    _password.dispose();
    super.dispose();
  }

  Future<void> _signIn() async {
    final email = _email.text.trim();
    final password = _password.text;
    if (email.isEmpty || password.isEmpty) {
      setState(() => _failure = const AuthFailure(AuthProblem.emptyFields));
      return;
    }
    setState(() {
      _loading = true;
      _failure = null;
    });
    try {
      final signIn = widget.onSignIn ?? _auth.signInWithEmail;
      await signIn(email, password);
      // No navigation here: main.dart listens to the sign-in state and swaps the screen.
    } on AuthFailure catch (f) {
      if (mounted) setState(() => _failure = f);
    } on FirebaseAuthException catch (e) {
      if (mounted) setState(() => _failure = AuthFailure(AuthProblem.wrongDetails, e.code));
    } catch (_) {
      if (mounted) setState(() => _failure = const AuthFailure(AuthProblem.wrongDetails));
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _google() async {
    setState(() {
      _googleBusy = true;
      _failure = null;
    });
    try {
      await _auth.signInWithGoogle();
    } on AuthFailure catch (f) {
      if (mounted) setState(() => _failure = f);
    } finally {
      if (mounted) setState(() => _googleBusy = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    final scheme = Theme.of(context).colorScheme;
    final busy = _loading || _googleBusy;
    return Scaffold(
      body: SingleChildScrollView(
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            CorkBand(
              child: PinnedNote(
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    const BoardLogo(size: 52),
                    const SizedBox(height: 6),
                    Text(t.boardTitle, style: noteTitleStyle(context)),
                    Text(t.boardTagline, style: const TextStyle(fontSize: 12.5)),
                  ],
                ),
              ),
            ),
            SafeArea(
              top: false,
              child: Padding(
                padding: const EdgeInsets.fromLTRB(24, 20, 24, 16),
                child: AutofillGroup(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      AuthTitle(t.welcomeBack),
                      const SizedBox(height: 14),
                      AuthField(
                        key: const Key('email'),
                        controller: _email,
                        label: t.email,
                        keyboardType: TextInputType.emailAddress,
                        autofillHints: const [AutofillHints.email],
                        textInputAction: TextInputAction.next,
                      ),
                      const SizedBox(height: 12),
                      AuthField(
                        key: const Key('password'),
                        controller: _password,
                        label: t.password,
                        obscure: _hidden,
                        autofillHints: const [AutofillHints.password],
                        trailing: ShowHide(hidden: _hidden, onTap: () => setState(() => _hidden = !_hidden)),
                      ),
                      const SizedBox(height: 18),
                      AuthButton(text: t.signIn, busy: _loading, onPressed: busy ? null : _signIn),
                      if (_failure != null) ...[const SizedBox(height: 12), ProblemText(_failure!)],
                      const SizedBox(height: 14),
                      const OrDivider(),
                      const SizedBox(height: 14),
                      AltButton(icon: const GoogleMark(), text: t.continueGoogle, busy: _googleBusy, onPressed: busy ? null : _google),
                      const SizedBox(height: 10),
                      AltButton(
                        icon: Icon(Icons.phone_outlined, size: 18, color: scheme.onSurface),
                        text: t.continuePhone,
                        onPressed: busy ? null : () => Navigator.of(context).push(MaterialPageRoute(builder: (_) => const PhoneScreen())),
                      ),
                      const SizedBox(height: 8),
                      SwitchLink(
                        question: t.newHere,
                        action: t.createAccountLink,
                        onTap: () => Navigator.of(context).push(MaterialPageRoute(builder: (_) => const RegisterScreen())),
                      ),
                    ],
                  ),
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
