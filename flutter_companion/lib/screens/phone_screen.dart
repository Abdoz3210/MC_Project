import 'dart:async';

import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';

import '../data/auth_service.dart';
import '../data/phone_rules.dart';
import '../l10n/app_localizations.dart';
import '../theme.dart';
import '../widgets/auth_parts.dart';

/// "Continue with phone number": the number, then the 6-digit SMS code.
/// Test numbers set in the Firebase console send no SMS and always take their fixed code.
class PhoneScreen extends StatefulWidget {
  const PhoneScreen({super.key, this.auth});

  final AuthService? auth;

  @override
  State<PhoneScreen> createState() => _PhoneScreenState();
}

class _PhoneScreenState extends State<PhoneScreen> {
  final _number = TextEditingController();
  final _code = TextEditingController();
  final _codeFocus = FocusNode();
  Country _country = PhoneRules.countries.first;
  String _full = '';
  String? _verificationId;
  int? _resendToken;
  bool _busy = false;
  int _resendIn = 0;
  Timer? _timer;
  AuthFailure? _failure;

  AuthService get _auth => widget.auth ?? AuthService();
  bool get _codeStep => _verificationId != null;

  @override
  void dispose() {
    _timer?.cancel();
    _number.dispose();
    _code.dispose();
    _codeFocus.dispose();
    super.dispose();
  }

  void _done() {
    if (mounted) Navigator.of(context).popUntil((r) => r.isFirst);
  }

  Future<void> _send({bool resend = false}) async {
    final full = PhoneRules.fullNumber(_country, _number.text);
    if (full == null) {
      setState(() => _failure = const AuthFailure(AuthProblem.invalidNumber));
      return;
    }
    setState(() {
      _busy = true;
      _failure = null;
      _full = full;
    });
    await _auth.sendCode(
      fullNumber: full,
      resendToken: resend ? _resendToken : null,
      onSent: (id, token) {
        if (!mounted) return;
        setState(() {
          _verificationId = id;
          _resendToken = token;
          _busy = false;
          _code.clear();
        });
        _startTimer();
        _codeFocus.requestFocus();
      },
      onAutoSignedIn: _done,
      onFailed: (f) {
        if (mounted) {
          setState(() {
            _busy = false;
            _failure = f;
          });
        }
      },
    );
  }

  void _startTimer() {
    _timer?.cancel();
    setState(() => _resendIn = PhoneRules.resendSeconds);
    _timer = Timer.periodic(const Duration(seconds: 1), (timer) {
      if (!mounted || _resendIn <= 0) return timer.cancel();
      setState(() => _resendIn--);
    });
  }

  void _onCode(String value) {
    final code = PhoneRules.cleanCode(value);
    if (code != value) _code.value = TextEditingValue(text: code, selection: TextSelection.collapsed(offset: code.length));
    setState(() => _failure = null);
    if (PhoneRules.isCompleteCode(code)) _verify();
  }

  Future<void> _verify() async {
    final id = _verificationId;
    if (id == null || _busy || !PhoneRules.isCompleteCode(_code.text)) return;
    setState(() {
      _busy = true;
      _failure = null;
    });
    try {
      await _auth.verifyCode(id, _code.text);
      _done();
    } on AuthFailure catch (f) {
      if (mounted) {
        setState(() {
          _failure = f;
          _code.clear();
        });
      }
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  void _editNumber() {
    _timer?.cancel();
    setState(() {
      _verificationId = null;
      _failure = null;
      _busy = false;
    });
  }

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    final scheme = Theme.of(context).colorScheme;
    return PopScope(
      canPop: !_codeStep,
      onPopInvokedWithResult: (didPop, _) {
        if (!didPop) _editNumber();
      },
      child: Scaffold(
        body: SafeArea(
          child: Column(
            children: [
              Expanded(
                child: SingleChildScrollView(
                  padding: const EdgeInsets.fromLTRB(8, 4, 8, 16),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      IconButton(
                        tooltip: t.back,
                        icon: const Icon(Icons.arrow_back),
                        onPressed: () => _codeStep ? _editNumber() : Navigator.of(context).maybePop(),
                      ),
                      Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 16),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.stretch,
                          children: [
                            if (!_codeStep) ..._numberStep(t, scheme) else ..._codeStepWidgets(t, scheme),
                            if (_failure != null) ...[const SizedBox(height: 12), ProblemText(_failure!)],
                          ],
                        ),
                      ),
                    ],
                  ),
                ),
              ),
              Padding(
                padding: const EdgeInsets.fromLTRB(24, 8, 24, 20),
                child: SizedBox(
                  width: double.infinity,
                  child: PinnedNote(
                    paper: 3,
                    tilt: -1,
                    circleSize: 150,
                    child: Text(_codeStep ? t.codeHint : t.phoneHintNumber, style: const TextStyle(fontSize: 13, height: 1.4)),
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  List<Widget> _numberStep(AppLocalizations t, ColorScheme scheme) => [
        AuthTitle(t.phoneTitle),
        const SizedBox(height: 8),
        Text(t.phoneSubtitle, style: TextStyle(color: scheme.onSurfaceVariant, fontSize: 15)),
        const SizedBox(height: 18),
        Row(
          crossAxisAlignment: CrossAxisAlignment.end,
          children: [
            _CountryPicker(value: _country, onChanged: (c) => setState(() => _country = c)),
            const SizedBox(width: 10),
            Expanded(
              child: AuthField(
                key: const Key('phoneNumber'),
                controller: _number,
                label: t.phoneNumber,
                keyboardType: TextInputType.phone,
                autofillHints: const [AutofillHints.telephoneNumberNational],
                onChanged: (_) => setState(() => _failure = null),
              ),
            ),
          ],
        ),
        const SizedBox(height: 18),
        AuthButton(text: t.sendCode, busy: _busy, onPressed: _number.text.trim().isEmpty ? null : _send),
      ];

  List<Widget> _codeStepWidgets(AppLocalizations t, ColorScheme scheme) => [
        AuthTitle(t.codeTitle),
        const SizedBox(height: 8),
        Text(t.sentTo(PhoneRules.pretty(_full)), style: TextStyle(color: scheme.onSurfaceVariant, fontSize: 15)),
        Align(
          alignment: AlignmentDirectional.centerStart,
          child: TextButton(
            style: TextButton.styleFrom(padding: EdgeInsets.zero),
            onPressed: _editNumber,
            child: Text(caps(context, t.wrongNumber), style: const TextStyle(fontWeight: FontWeight.w700)),
          ),
        ),
        const SizedBox(height: 8),
        _CodeBoxes(controller: _code, focusNode: _codeFocus, enabled: !_busy, onChanged: _onCode),
        const SizedBox(height: 12),
        if (_resendIn > 0)
          Text(t.resendIn(PhoneRules.countdown(_resendIn)), style: TextStyle(color: scheme.onSurfaceVariant))
        else
          Align(
            alignment: AlignmentDirectional.centerStart,
            child: TextButton(
              style: TextButton.styleFrom(padding: EdgeInsets.zero),
              onPressed: _busy ? null : () => _send(resend: true),
              child: Text(caps(context, t.resendCode)),
            ),
          ),
        const SizedBox(height: 14),
        AuthButton(text: t.verify, busy: _busy, onPressed: PhoneRules.isCompleteCode(_code.text) ? _verify : null),
      ];
}

/// Flag and calling code, in the same shape as the fields next to it.
class _CountryPicker extends StatelessWidget {
  const _CountryPicker({required this.value, required this.onChanged});
  final Country value;
  final ValueChanged<Country> onChanged;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final style = styleOf(context);
    final BoxDecoration decoration = switch (style) {
      AppStyle.nile => BoxDecoration(border: Border(bottom: BorderSide(color: scheme.onSurfaceVariant, width: 1.5))),
      AppStyle.ink => BoxDecoration(border: Border.all(color: scheme.onSurface)),
      AppStyle.circle => BoxDecoration(color: scheme.surfaceContainerLow, borderRadius: BorderRadius.circular(999), border: Border.all(color: scheme.outlineVariant)),
      AppStyle.bayt => BoxDecoration(
          color: scheme.surfaceContainerLow,
          borderRadius: BorderRadius.circular(StyleExtras.of(context).corner),
          border: Border.all(color: scheme.outlineVariant)),
    };
    return PopupMenuButton<Country>(
      initialValue: value,
      onSelected: onChanged,
      itemBuilder: (_) => [
        for (final c in PhoneRules.countries) PopupMenuItem(value: c, child: Text('${c.flag}  ${c.dialCode}')),
      ],
      child: Container(
        height: 56,
        padding: const EdgeInsets.symmetric(horizontal: 14),
        decoration: decoration,
        alignment: Alignment.center,
        child: Text('${value.flag} ${value.dialCode}', textDirection: TextDirection.ltr, style: const TextStyle(fontSize: 16)),
      ),
    );
  }
}

/// Six boxes over one hidden field, so typing, pasting and Android's auto-fill all work.
class _CodeBoxes extends StatelessWidget {
  const _CodeBoxes({required this.controller, required this.focusNode, required this.enabled, required this.onChanged});
  final TextEditingController controller;
  final FocusNode focusNode;
  final bool enabled;
  final ValueChanged<String> onChanged;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final style = styleOf(context);
    return Stack(
      children: [
        Directionality(
          textDirection: TextDirection.ltr,
          child: ValueListenableBuilder<TextEditingValue>(
            valueListenable: controller,
            builder: (context, v, _) => Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                for (var i = 0; i < PhoneRules.codeLength; i++) _box(scheme, style, i < v.text.length ? v.text[i] : '', i == v.text.length),
              ],
            ),
          ),
        ),
        Positioned.fill(
          child: Opacity(
            opacity: 0,
            child: TextField(
              key: const Key('smsCode'),
              controller: controller,
              focusNode: focusNode,
              enabled: enabled,
              autofocus: true,
              keyboardType: TextInputType.number,
              autofillHints: const [AutofillHints.oneTimeCode],
              inputFormatters: [FilteringTextInputFormatter.digitsOnly, LengthLimitingTextInputFormatter(PhoneRules.codeLength)],
              onChanged: onChanged,
              showCursor: false,
            ),
          ),
        ),
      ],
    );
  }

  Widget _box(ColorScheme scheme, AppStyle style, String digit, bool current) {
    final text = Text(digit, style: TextStyle(fontSize: 22, fontWeight: FontWeight.w600, fontFamily: style == AppStyle.ink ? 'PlexMono' : null));
    switch (style) {
      case AppStyle.nile:
        return Container(
          width: 40,
          height: 52,
          alignment: Alignment.center,
          decoration: BoxDecoration(border: Border(bottom: BorderSide(color: digit.isNotEmpty || current ? scheme.primary : scheme.onSurfaceVariant, width: 2))),
          child: text,
        );
      case AppStyle.circle:
        return Container(
          width: 46,
          height: 46,
          alignment: Alignment.center,
          decoration: BoxDecoration(
            shape: BoxShape.circle,
            color: digit.isNotEmpty ? scheme.primaryContainer : scheme.surfaceContainerHigh,
            border: current ? Border.all(color: scheme.primary, width: 2) : null,
          ),
          child: DefaultTextStyle.merge(style: TextStyle(color: scheme.onPrimaryContainer), child: text),
        );
      case AppStyle.ink:
        return Container(
          width: 44,
          height: 52,
          alignment: Alignment.center,
          decoration: BoxDecoration(border: Border.all(color: scheme.onSurface, width: current ? 2 : 1)),
          child: text,
        );
      case AppStyle.bayt:
        return Container(
          width: 46,
          height: 56,
          alignment: Alignment.center,
          decoration: BoxDecoration(
            color: scheme.surfaceContainerLow,
            borderRadius: BorderRadius.circular(14),
            border: Border.all(color: current ? scheme.primary : scheme.outlineVariant, width: current ? 2 : 1),
          ),
          child: text,
        );
    }
  }
}
