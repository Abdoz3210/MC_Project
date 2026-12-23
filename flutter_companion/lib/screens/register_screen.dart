import 'package:material_ui/material_ui.dart';

import '../data/auth_service.dart';
import '../l10n/app_localizations.dart';
import '../widgets/auth_parts.dart';

/// Create an account: the same account then works in La Familia too.
class RegisterScreen extends StatefulWidget {
  const RegisterScreen({super.key, this.auth});

  final AuthService? auth;

  @override
  State<RegisterScreen> createState() => _RegisterScreenState();
}

class _RegisterScreenState extends State<RegisterScreen> {
  final _name = TextEditingController();
  final _email = TextEditingController();
  final _password = TextEditingController();
  bool _hidden = true;
  bool _busy = false;
  bool _googleBusy = false;
  AuthFailure? _failure;
  String? _nameError;

  AuthService get _auth => widget.auth ?? AuthService();

  @override
  void dispose() {
    _name.dispose();
    _email.dispose();
    _password.dispose();
    super.dispose();
  }

  void _close() {
    // Signed in: main.dart shows the board under this page, so leave the sign-in pages.
    if (mounted) Navigator.of(context).popUntil((r) => r.isFirst);
  }

  Future<void> _create() async {
    final t = AppLocalizations.of(context)!;
    final name = _name.text.trim();
    final email = _email.text.trim();
    final password = _password.text;
    if (name.isEmpty) {
      setState(() => _nameError = t.errName);
      return;
    }
    AuthProblem? local;
    if (email.isEmpty || password.isEmpty) {
      local = AuthProblem.emptyFields;
    } else if (!RegExp(r'^[^@\s]+@[^@\s]+\.[^@\s]+$').hasMatch(email)) {
      local = AuthProblem.badEmail;
    } else if (password.length < 6) {
      local = AuthProblem.weakPassword;
    }
    if (local != null) {
      setState(() => _failure = AuthFailure(local!));
      return;
    }
    setState(() {
      _busy = true;
      _failure = null;
      _nameError = null;
    });
    try {
      await _auth.register(name, email, password);
      _close();
    } on AuthFailure catch (f) {
      if (mounted) setState(() => _failure = f);
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<void> _google() async {
    setState(() {
      _googleBusy = true;
      _failure = null;
    });
    try {
      await _auth.signInWithGoogle();
      _close();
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
    final busy = _busy || _googleBusy;
    final circle = styleOf(context).name == 'circle';
    return Scaffold(
      body: SingleChildScrollView(
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            CorkBand(
              height: circle ? 262 : 190,
              child: Stack(children: [
                Center(
                  child: PinnedNote(
                    paper: 2,
                    tilt: 1.5,
                    circleSize: 212,
                    child: Column(mainAxisSize: MainAxisSize.min, children: [
                      Text(t.joinTitle, style: noteTitleStyle(context)),
                      const SizedBox(height: 4),
                      Text(t.joinSub, style: const TextStyle(fontSize: 12.5)),
                    ]),
                  ),
                ),
                PositionedDirectional(
                  start: 4,
                  top: 4,
                  child: IconButton(
                    tooltip: t.back,
                    icon: const Icon(Icons.arrow_back),
                    onPressed: () => Navigator.of(context).maybePop(),
                  ),
                ),
              ]),
            ),
            SafeArea(
              top: false,
              child: Padding(
                padding: const EdgeInsets.fromLTRB(24, 20, 24, 16),
                child: AutofillGroup(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      AuthTitle(t.createAccount),
                      const SizedBox(height: 14),
                      AuthField(
                        key: const Key('name'),
                        controller: _name,
                        label: t.yourName,
                        autofillHints: const [AutofillHints.name],
                        textInputAction: TextInputAction.next,
                        onChanged: (_) => setState(() => _nameError = null),
                      ),
                      if (_nameError != null)
                        Padding(
                          padding: const EdgeInsets.only(top: 4),
                          child: Text(_nameError!, style: TextStyle(color: scheme.error)),
                        ),
                      const SizedBox(height: 12),
                      AuthField(
                        key: const Key('newEmail'),
                        controller: _email,
                        label: t.email,
                        keyboardType: TextInputType.emailAddress,
                        autofillHints: const [AutofillHints.email],
                        textInputAction: TextInputAction.next,
                      ),
                      const SizedBox(height: 12),
                      AuthField(
                        key: const Key('newPassword'),
                        controller: _password,
                        label: t.password,
                        obscure: _hidden,
                        autofillHints: const [AutofillHints.newPassword],
                        trailing: ShowHide(hidden: _hidden, onTap: () => setState(() => _hidden = !_hidden)),
                      ),
                      const SizedBox(height: 8),
                      Text(t.passwordRule, style: TextStyle(fontSize: 12.5, color: scheme.onSurfaceVariant)),
                      const SizedBox(height: 14),
                      AuthButton(text: t.createAccount, busy: _busy, onPressed: busy ? null : _create),
                      if (_failure != null) ...[const SizedBox(height: 12), ProblemText(_failure!)],
                      const SizedBox(height: 14),
                      const OrDivider(),
                      const SizedBox(height: 14),
                      AltButton(icon: const GoogleMark(), text: t.continueGoogle, busy: _googleBusy, onPressed: busy ? null : _google),
                      const SizedBox(height: 8),
                      SwitchLink(question: t.haveAccount, action: t.signIn, onTap: () => Navigator.of(context).maybePop()),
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
