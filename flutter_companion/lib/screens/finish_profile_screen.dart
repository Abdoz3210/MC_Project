import 'dart:typed_data';

import 'package:firebase_auth/firebase_auth.dart';
import 'package:image_picker/image_picker.dart';
import 'package:material_ui/material_ui.dart';

import '../data/auth_service.dart';
import '../data/phone_rules.dart';
import '../l10n/app_localizations.dart';
import '../theme.dart';
import '../widgets/auth_parts.dart';

/// "One last step" for a new phone account, which has no name yet: name, status, and an
/// optional photo (saved the same way as in La Familia, so it shows in both apps).
class FinishProfileScreen extends StatefulWidget {
  const FinishProfileScreen({super.key, this.auth});

  final AuthService? auth;

  @override
  State<FinishProfileScreen> createState() => _FinishProfileScreenState();
}

class _FinishProfileScreenState extends State<FinishProfileScreen> {
  final _name = TextEditingController();
  final _status = TextEditingController(text: AuthService.defaultStatus);
  Uint8List? _photo;
  bool _busy = false;
  String? _nameError;
  AuthFailure? _failure;

  @override
  void dispose() {
    _name.dispose();
    _status.dispose();
    super.dispose();
  }

  Future<void> _pickPhoto() async {
    // Small and square-ish already: La Familia keeps profile photos under 64 KB.
    final file = await ImagePicker().pickImage(source: ImageSource.gallery, maxWidth: 256, maxHeight: 256, imageQuality: 80);
    if (file == null) return;
    final bytes = await file.readAsBytes();
    if (mounted) setState(() => _photo = bytes);
  }

  Future<void> _save() async {
    final t = AppLocalizations.of(context)!;
    final name = _name.text.trim();
    if (name.isEmpty) {
      setState(() => _nameError = t.errName);
      return;
    }
    setState(() {
      _busy = true;
      _failure = null;
    });
    try {
      // main.dart sees the new name and opens the board.
      await (widget.auth ?? AuthService()).finishProfile(name, _status.text.trim(), _photo);
    } catch (_) {
      if (mounted) setState(() => _failure = const AuthFailure(AuthProblem.failed));
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    final scheme = Theme.of(context).colorScheme;
    final style = styleOf(context);
    final square = style == AppStyle.ink;
    final number = FirebaseAuth.instance.currentUser?.phoneNumber ?? '';
    return Scaffold(
      body: SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.fromLTRB(24, 40, 24, 24),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              AuthTitle(t.lastStepTitle, center: true),
              const SizedBox(height: 6),
              Text(t.lastStepSub, textAlign: TextAlign.center, style: TextStyle(color: scheme.onSurfaceVariant)),
              const SizedBox(height: 18),
              Center(
                child: Semantics(
                  button: true,
                  label: t.addPhoto,
                  child: InkWell(
                    customBorder: square ? const RoundedRectangleBorder() : const CircleBorder(),
                    onTap: _busy ? null : _pickPhoto,
                    child: SizedBox(
                      width: 112,
                      height: 112,
                      child: Stack(children: [
                        Container(
                          width: 112,
                          height: 112,
                          clipBehavior: Clip.antiAlias,
                          decoration: BoxDecoration(
                            color: scheme.surfaceContainerHigh,
                            shape: square ? BoxShape.rectangle : BoxShape.circle,
                            border: square ? Border.all(color: scheme.onSurface, width: 1.5) : null,
                          ),
                          child: _photo != null
                              ? Image.memory(_photo!, fit: BoxFit.cover)
                              : Icon(Icons.photo_camera_outlined, size: 32, color: scheme.onSurfaceVariant),
                        ),
                        PositionedDirectional(
                          end: 2,
                          bottom: 2,
                          child: Container(
                            width: 34,
                            height: 34,
                            decoration: BoxDecoration(
                              color: style == AppStyle.circle ? scheme.tertiary : scheme.primary,
                              shape: square ? BoxShape.rectangle : BoxShape.circle,
                            ),
                            child: Icon(Icons.add, color: style == AppStyle.circle ? scheme.onTertiaryContainer : scheme.onPrimary),
                          ),
                        ),
                      ]),
                    ),
                  ),
                ),
              ),
              const SizedBox(height: 6),
              Text(t.addPhoto, textAlign: TextAlign.center, style: TextStyle(fontSize: 12.5, color: scheme.onSurfaceVariant)),
              const SizedBox(height: 16),
              AuthField(
                key: const Key('finishName'),
                controller: _name,
                label: t.yourName,
                autofillHints: const [AutofillHints.name],
                onChanged: (_) => setState(() => _nameError = null),
              ),
              if (_nameError != null)
                Padding(padding: const EdgeInsets.only(top: 4), child: Text(_nameError!, style: TextStyle(color: scheme.error))),
              const SizedBox(height: 12),
              AuthField(controller: _status, label: t.status),
              const SizedBox(height: 18),
              AuthButton(text: t.continueButton, busy: _busy, onPressed: _save),
              if (_failure != null) ...[const SizedBox(height: 12), ProblemText(_failure!)],
              const SizedBox(height: 12),
              if (number.isNotEmpty)
                Text(t.signedInWith(PhoneRules.pretty(number)), textAlign: TextAlign.center, style: TextStyle(fontSize: 12.5, color: scheme.onSurfaceVariant)),
            ],
          ),
        ),
      ),
    );
  }
}
