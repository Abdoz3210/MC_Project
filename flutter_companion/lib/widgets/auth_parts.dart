import 'dart:math' as math;

import 'package:flutter/foundation.dart';
import 'package:material_ui/material_ui.dart';

import '../data/auth_service.dart';
import '../l10n/app_localizations.dart';
import '../theme.dart';

/// Pieces shared by the sign-in screens, each drawn the way the picked style draws things:
/// Bayt paper notes on cork, Nile flat cards and underlined fields, Circle round notes and
/// pills, Ink square outlines and mono capitals.

AppStyle styleOf(BuildContext context) => StyleExtras.of(context).style;
bool isInk(BuildContext context) => styleOf(context) == AppStyle.ink;

/// Ink writes its labels and buttons in capitals.
String caps(BuildContext context, String s) => isInk(context) ? s.toUpperCase() : s;

const _notesLight = [Color(0xFFFBE7A6), Color(0xFFF4C9B8), Color(0xFFCFE3C8), Color(0xFFD9E2F5)];
const _notesDark = [Color(0xFF5C4A1C), Color(0xFF5A3328), Color(0xFF2F4A3E), Color(0xFF2A3550)];

Color notePaper(BuildContext context, int i) =>
    (Theme.of(context).brightness == Brightness.dark ? _notesDark : _notesLight)[i % 4];

/// The cork strip at the top, with a note pinned on it.
class CorkBand extends StatelessWidget {
  const CorkBand({super.key, required this.child, this.height = 250});

  final Widget child;
  final double height;

  @override
  Widget build(BuildContext context) {
    final extras = StyleExtras.of(context);
    final scheme = Theme.of(context).colorScheme;
    final style = extras.style;
    final radius = style == AppStyle.bayt || style == AppStyle.circle
        ? BorderRadius.vertical(bottom: Radius.circular(extras.corner + 10))
        : BorderRadius.zero;
    final color = switch (style) {
      AppStyle.bayt => extras.cork,
      AppStyle.ink => scheme.surface,
      _ => scheme.surfaceContainerHigh,
    };
    final border = switch (style) {
      AppStyle.ink => Border(bottom: BorderSide(color: scheme.onSurface, width: 1.5)),
      AppStyle.nile => Border(bottom: BorderSide(color: scheme.outlineVariant)),
      _ => null,
    };
    return Container(
      height: height + MediaQuery.paddingOf(context).top,
      padding: EdgeInsets.only(top: MediaQuery.paddingOf(context).top),
      decoration: BoxDecoration(color: color, borderRadius: radius, border: border),
      child: CustomPaint(
        painter: style == AppStyle.bayt ? _CorkDots(Theme.of(context).brightness == Brightness.dark) : null,
        child: Center(child: child),
      ),
    );
  }
}

class _CorkDots extends CustomPainter {
  _CorkDots(this.dark);
  final bool dark;

  @override
  void paint(Canvas canvas, Size size) {
    final paint = Paint()..color = dark ? const Color(0x10FFFFFF) : const Color(0x14000000);
    for (double y = 4; y < size.height; y += 9) {
      for (double x = 4; x < size.width; x += 9) {
        canvas.drawCircle(Offset(x, y), 1, paint);
      }
    }
  }

  @override
  bool shouldRepaint(_CorkDots old) => old.dark != dark;
}

/// A note pinned to the board: tilted paper (Bayt), a card with a coloured strip (Nile),
/// a round sticker (Circle) or an outlined square (Ink).
class PinnedNote extends StatelessWidget {
  const PinnedNote({super.key, required this.child, this.paper = 0, this.tilt = -2, this.circleSize = 196});

  final Widget child;
  final int paper;
  final double tilt;
  final double circleSize;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final dark = Theme.of(context).brightness == Brightness.dark;
    final style = styleOf(context);
    final Widget box;
    Color? pin = scheme.primary;
    switch (style) {
      case AppStyle.bayt:
        box = Transform.rotate(
          angle: tilt * math.pi / 180,
          child: Container(
            padding: const EdgeInsets.fromLTRB(18, 18, 18, 14),
            decoration: BoxDecoration(
              color: notePaper(context, paper),
              borderRadius: BorderRadius.circular(4),
              boxShadow: const [BoxShadow(color: Color(0x1F000000), blurRadius: 14, offset: Offset(0, 6))],
            ),
            child: DefaultTextStyle.merge(style: TextStyle(color: dark ? scheme.onSurface : const Color(0xFF2B1E12)), child: child),
          ),
        );
      case AppStyle.nile:
        pin = null;
        box = Container(
          padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 16),
          decoration: BoxDecoration(
            color: scheme.surfaceContainerLow,
            borderRadius: BorderRadius.circular(6),
            border: Border(top: BorderSide(color: scheme.primary, width: 5)),
            boxShadow: [BoxShadow(color: scheme.outlineVariant, offset: const Offset(0, 2))],
          ),
          child: child,
        );
      case AppStyle.circle:
        box = Container(
          width: circleSize,
          height: circleSize,
          // The square inside a circle is about 70% of it; the text shrinks to fit there.
          padding: EdgeInsets.all(circleSize * 0.15),
          alignment: Alignment.center,
          decoration: BoxDecoration(color: scheme.tertiaryContainer, shape: BoxShape.circle),
          child: FittedBox(
            fit: BoxFit.scaleDown,
            child: DefaultTextStyle.merge(style: TextStyle(color: scheme.onTertiaryContainer), child: child),
          ),
        );
      case AppStyle.ink:
        pin = scheme.onSurface;
        box = Container(
          padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 16),
          decoration: BoxDecoration(
            color: scheme.surfaceContainerLow,
            border: Border.all(color: scheme.onSurface, width: 1.5),
          ),
          child: child,
        );
    }
    return Stack(
      clipBehavior: Clip.none,
      alignment: Alignment.topCenter,
      children: [
        DefaultTextStyle.merge(textAlign: TextAlign.center, child: box),
        if (pin != null)
          Positioned(
            top: style == AppStyle.ink ? -6 : -8,
            child: Container(
              width: style == AppStyle.ink ? 12 : 16,
              height: style == AppStyle.ink ? 12 : 16,
              decoration: BoxDecoration(
                color: pin,
                shape: style == AppStyle.ink ? BoxShape.rectangle : BoxShape.circle,
                boxShadow: style == AppStyle.ink ? null : const [BoxShadow(color: Color(0x40000000), offset: Offset(0, 2))],
              ),
            ),
          ),
      ],
    );
  }
}

/// The heading font without a colour, so text on a note takes the note's ink.
TextStyle noteTitleStyle(BuildContext context) {
  final s = Theme.of(context).textTheme.titleLarge!;
  return TextStyle(fontFamily: s.fontFamily, fontSize: s.fontSize, fontWeight: s.fontWeight, fontVariations: s.fontVariations, height: 1.15);
}

/// Heading in the style's heading font.
class AuthTitle extends StatelessWidget {
  const AuthTitle(this.text, {super.key, this.center = false});
  final String text;
  final bool center;

  @override
  Widget build(BuildContext context) => Text(
        caps(context, text),
        textAlign: center ? TextAlign.center : TextAlign.start,
        style: Theme.of(context).textTheme.headlineSmall,
      );
}

/// A text field drawn the style's way: soft card (Bayt), underline (Nile), pill (Circle),
/// square outline with a capital label above it (Ink).
class AuthField extends StatelessWidget {
  const AuthField({
    super.key,
    required this.controller,
    required this.label,
    this.keyboardType,
    this.obscure = false,
    this.trailing,
    this.onChanged,
    this.autofillHints,
    this.textInputAction,
  });

  final TextEditingController controller;
  final String label;
  final TextInputType? keyboardType;
  final bool obscure;
  final Widget? trailing;
  final ValueChanged<String>? onChanged;
  final Iterable<String>? autofillHints;
  final TextInputAction? textInputAction;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final style = styleOf(context);
    final InputDecoration decoration;
    switch (style) {
      case AppStyle.nile:
        decoration = InputDecoration(
          labelText: label,
          filled: false,
          suffixIcon: trailing,
          contentPadding: const EdgeInsets.symmetric(vertical: 10),
          border: UnderlineInputBorder(borderSide: BorderSide(color: scheme.onSurfaceVariant, width: 1.5)),
          enabledBorder: UnderlineInputBorder(borderSide: BorderSide(color: scheme.onSurfaceVariant, width: 1.5)),
          focusedBorder: UnderlineInputBorder(borderSide: BorderSide(color: scheme.primary, width: 2)),
        );
      case AppStyle.ink:
        final square = OutlineInputBorder(borderRadius: BorderRadius.zero, borderSide: BorderSide(color: scheme.onSurface));
        decoration = InputDecoration(
          filled: false,
          suffixIcon: trailing,
          border: square,
          enabledBorder: square,
          focusedBorder: square.copyWith(borderSide: BorderSide(color: scheme.primary, width: 2)),
        );
      case AppStyle.circle:
        decoration = InputDecoration(
          labelText: label,
          suffixIcon: trailing,
          contentPadding: const EdgeInsets.symmetric(horizontal: 22, vertical: 16),
          border: OutlineInputBorder(borderRadius: BorderRadius.circular(999)),
          enabledBorder: OutlineInputBorder(borderRadius: BorderRadius.circular(999), borderSide: BorderSide(color: scheme.outlineVariant)),
          focusedBorder: OutlineInputBorder(borderRadius: BorderRadius.circular(999), borderSide: BorderSide(color: scheme.primary, width: 2)),
        );
      case AppStyle.bayt:
        decoration = InputDecoration(labelText: label, suffixIcon: trailing);
    }
    final field = TextField(
      controller: controller,
      keyboardType: keyboardType,
      obscureText: obscure,
      onChanged: onChanged,
      autofillHints: autofillHints,
      textInputAction: textInputAction,
      decoration: decoration,
    );
    if (style != AppStyle.ink) return field;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        Text(label.toUpperCase(),
            style: TextStyle(fontFamily: 'PlexMono', fontSize: 11, letterSpacing: 0.9, color: scheme.onSurfaceVariant)),
        const SizedBox(height: 4),
        field,
      ],
    );
  }
}

/// "Show" / "Hide" inside a password field.
class ShowHide extends StatelessWidget {
  const ShowHide({super.key, required this.hidden, required this.onTap});
  final bool hidden;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    return TextButton(onPressed: onTap, child: Text(caps(context, hidden ? t.showPassword : t.hidePassword)));
  }
}

OutlinedBorder _shape(BuildContext context) => switch (styleOf(context)) {
      AppStyle.circle => const StadiumBorder(),
      AppStyle.ink => const RoundedRectangleBorder(),
      _ => RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
    };

/// The main button, with a spinner while busy.
class AuthButton extends StatelessWidget {
  const AuthButton({super.key, required this.text, required this.onPressed, this.busy = false});
  final String text;
  final VoidCallback? onPressed;
  final bool busy;

  @override
  Widget build(BuildContext context) {
    final ink = isInk(context);
    return FilledButton(
      style: FilledButton.styleFrom(shape: _shape(context), minimumSize: const Size.fromHeight(52)),
      onPressed: busy ? null : onPressed,
      child: busy
          ? const SizedBox(height: 20, width: 20, child: CircularProgressIndicator(strokeWidth: 2))
          : Text(caps(context, text),
              style: ink ? const TextStyle(fontFamily: 'PlexMono', letterSpacing: 1, fontWeight: FontWeight.w700) : null),
    );
  }
}

/// "Continue with Google" / "Continue with phone number".
class AltButton extends StatelessWidget {
  const AltButton({super.key, required this.icon, required this.text, required this.onPressed, this.busy = false});
  final Widget icon;
  final String text;
  final VoidCallback? onPressed;
  final bool busy;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final style = styleOf(context);
    final side = switch (style) {
      AppStyle.circle => BorderSide(color: scheme.onSurface, width: 2),
      AppStyle.ink => BorderSide(color: scheme.onSurface, width: 1.5),
      _ => BorderSide(color: scheme.outlineVariant),
    };
    final bg = style == AppStyle.bayt || style == AppStyle.nile ? scheme.surfaceContainerLow : null;
    return OutlinedButton(
      style: OutlinedButton.styleFrom(
        shape: _shape(context),
        side: side,
        backgroundColor: bg,
        foregroundColor: scheme.onSurface,
        minimumSize: const Size.fromHeight(50),
      ),
      onPressed: busy ? null : onPressed,
      child: busy
          ? const SizedBox(height: 18, width: 18, child: CircularProgressIndicator(strokeWidth: 2))
          : Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                icon,
                const SizedBox(width: 10),
                Flexible(
                  child: Text(
                    caps(context, text),
                    overflow: TextOverflow.ellipsis,
                    style: TextStyle(
                      fontWeight: FontWeight.w600,
                      fontFamily: style == AppStyle.ink ? 'PlexMono' : null,
                      fontSize: style == AppStyle.ink ? 13 : 15,
                    ),
                  ),
                ),
              ],
            ),
    );
  }
}

class OrDivider extends StatelessWidget {
  const OrDivider({super.key});

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final t = AppLocalizations.of(context)!;
    return Row(children: [
      Expanded(child: Divider(color: scheme.outlineVariant)),
      Padding(
        padding: const EdgeInsets.symmetric(horizontal: 12),
        child: Text(caps(context, t.orDivider), style: TextStyle(color: scheme.onSurfaceVariant, letterSpacing: isInk(context) ? 1.2 : 0)),
      ),
      Expanded(child: Divider(color: scheme.outlineVariant)),
    ]);
  }
}

/// "New here? Create an account" style line.
class SwitchLink extends StatelessWidget {
  const SwitchLink({super.key, required this.question, required this.action, required this.onTap});
  final String question, action;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Wrap(
      alignment: WrapAlignment.center,
      crossAxisAlignment: WrapCrossAlignment.center,
      children: [
        Text(question, style: TextStyle(color: scheme.onSurfaceVariant)),
        TextButton(onPressed: onTap, child: Text(caps(context, action), style: const TextStyle(fontWeight: FontWeight.w700))),
      ],
    );
  }
}

/// The Google "G", in its four colours.
class GoogleMark extends StatelessWidget {
  const GoogleMark({super.key, this.size = 18});
  final double size;

  @override
  Widget build(BuildContext context) => SizedBox(width: size, height: size, child: CustomPaint(painter: _GPainter()));
}

class _GPainter extends CustomPainter {
  @override
  void paint(Canvas canvas, Size size) {
    final s = size.width;
    final rect = Rect.fromLTWH(s * .12, s * .12, s * .76, s * .76);
    final p = Paint()
      ..style = PaintingStyle.stroke
      ..strokeWidth = s * .2;
    void arc(Color c, double from, double sweep) => canvas.drawArc(rect, from * math.pi / 180, sweep * math.pi / 180, false, p..color = c);
    arc(const Color(0xFFEA4335), 200, 115);
    arc(const Color(0xFFFBBC05), 135, 70);
    arc(const Color(0xFF34A853), 40, 100);
    arc(const Color(0xFF4285F4), -15, 55);
    canvas.drawRect(Rect.fromLTWH(s * .5, s * .42, s * .42, s * .16), Paint()..color = const Color(0xFF4285F4));
  }

  @override
  bool shouldRepaint(_GPainter old) => false;
}

/// The sentence for an [AuthProblem]; debug builds add Firebase's own code underneath.
class ProblemText extends StatelessWidget {
  const ProblemText(this.failure, {super.key});
  final AuthFailure failure;

  static String message(AppLocalizations t, AuthProblem p) => switch (p) {
        AuthProblem.emptyFields => t.emptyFields,
        AuthProblem.badEmail => t.errBadEmail,
        AuthProblem.weakPassword => t.errWeakPassword,
        AuthProblem.emailInUse => t.errEmailInUse,
        AuthProblem.wrongDetails => t.signInFailed,
        AuthProblem.googleNotSetUp => t.errGoogleNotSetUp,
        AuthProblem.googleFailed => t.errGoogleFailed,
        AuthProblem.invalidNumber => t.errInvalidNumber,
        AuthProblem.notAllowed => t.errNotAllowed,
        AuthProblem.tooMany => t.errTooMany,
        AuthProblem.wrongCode => t.errWrongCode,
        AuthProblem.codeExpired => t.errCodeExpired,
        AuthProblem.network => t.errNetwork,
        AuthProblem.failed => t.errFailed,
      };

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    final scheme = Theme.of(context).colorScheme;
    return Column(
      children: [
        Text(message(t, failure.problem), textAlign: TextAlign.center, style: TextStyle(color: scheme.error)),
        if (kDebugMode && failure.detail != null)
          Text(failure.detail!, style: TextStyle(fontFamily: 'PlexMono', fontSize: 11, color: scheme.onSurfaceVariant)),
      ],
    );
  }
}
