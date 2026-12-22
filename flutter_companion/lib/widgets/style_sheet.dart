import 'package:material_ui/material_ui.dart';

import '../data/style_settings.dart';
import '../l10n/app_localizations.dart';
import '../theme.dart';

/// Makes the style settings reachable from any screen below it (like a CompositionLocal in Compose).
class StyleScope extends InheritedNotifier<StyleSettings> {
  const StyleScope({super.key, required StyleSettings settings, required super.child}) : super(notifier: settings);

  static StyleSettings? maybeOf(BuildContext context) =>
      context.dependOnInheritedWidgetOfExactType<StyleScope>()?.notifier;
}

/// Opens the style picker: the four styles, then light, dark or follow the phone.
Future<void> showStyleSheet(BuildContext context, StyleSettings settings) {
  return showModalBottomSheet<void>(
    context: context,
    showDragHandle: true,
    isScrollControlled: true,
    builder: (_) => StyleScope(settings: settings, child: const _StyleSheet()),
  );
}

class _StyleSheet extends StatelessWidget {
  const _StyleSheet();

  @override
  Widget build(BuildContext context) {
    final t = AppLocalizations.of(context)!;
    final settings = StyleScope.maybeOf(context)!;
    final names = {
      AppStyle.bayt: (t.styleBayt, t.styleBaytLine),
      AppStyle.nile: (t.styleNile, t.styleNileLine),
      AppStyle.circle: (t.styleCircle, t.styleCircleLine),
      AppStyle.ink: (t.styleInk, t.styleInkLine),
    };
    return SafeArea(
      child: SingleChildScrollView(
        padding: const EdgeInsets.fromLTRB(16, 0, 16, 16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Text(t.style, style: Theme.of(context).textTheme.headlineSmall),
            const SizedBox(height: 8),
            RadioGroup<AppStyle>(
              groupValue: settings.style,
              onChanged: (style) => settings.setStyle(style!),
              child: Column(
                children: [
                  for (final style in AppStyle.values)
                    _StyleRow(style: style, name: names[style]!.$1, line: names[style]!.$2),
                ],
              ),
            ),
            const SizedBox(height: 12),
            SegmentedButton<ThemeMode>(
              segments: [
                ButtonSegment(
                  value: ThemeMode.system,
                  label: Text(t.modeSystem),
                  icon: const Icon(Icons.phone_android),
                ),
                ButtonSegment(
                  value: ThemeMode.light,
                  label: Text(t.modeLight),
                  icon: const Icon(Icons.light_mode_outlined),
                ),
                ButtonSegment(
                  value: ThemeMode.dark,
                  label: Text(t.modeDark),
                  icon: const Icon(Icons.dark_mode_outlined),
                ),
              ],
              selected: {settings.mode},
              onSelectionChanged: (picked) => settings.setMode(picked.first),
            ),
          ],
        ),
      ),
    );
  }
}

/// One style: its name in its own heading font, a line about it, and its main colours.
class _StyleRow extends StatelessWidget {
  const _StyleRow({required this.style, required this.name, required this.line});

  final AppStyle style;
  final String name, line;

  @override
  Widget build(BuildContext context) {
    final colors = Theme.of(context).colorScheme;
    final spec = styles[style]!;
    final p = Theme.of(context).brightness == Brightness.dark ? spec.dark : spec.light;
    return RadioListTile<AppStyle>(
      value: style,
      contentPadding: EdgeInsets.zero,
      title: Text(
        name,
        style: TextStyle(
          fontFamily: spec.heading,
          fontWeight: spec.headingWeight,
          fontVariations: [FontVariation('wght', spec.headingWeight.value.toDouble())],
          fontSize: 20,
          color: colors.onSurface,
        ),
      ),
      subtitle: Text(line),
      // Decorative: the name already says which style it is.
      secondary: ExcludeSemantics(
        child: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            for (final swatch in [p.background, p.primary, p.secondary, p.tertiaryContainer])
              Align(
                widthFactor: 0.75,
                child: Container(
                  width: 22,
                  height: 22,
                  decoration: BoxDecoration(
                    color: swatch,
                    shape: BoxShape.circle,
                    border: Border.all(color: colors.outlineVariant, width: 1.5),
                  ),
                ),
              ),
          ],
        ),
      ),
    );
  }
}
