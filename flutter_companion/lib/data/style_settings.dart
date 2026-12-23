import 'package:material_ui/material_ui.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../theme.dart';

/// The chosen style and light/dark mode, saved on the phone so the app opens the same way next time.
/// Same idea as La Familia's DataStore settings, with shared_preferences (key-value) in Flutter.
class StyleSettings extends ChangeNotifier {
  StyleSettings({
    AppStyle initialStyle = AppStyle.bayt,
    ThemeMode initialMode = ThemeMode.system,
    SharedPreferences? store,
  }) : _style = initialStyle,
       _mode = initialMode,
       _prefs = store;

  static const _styleKey = 'style';
  static const _modeKey = 'theme_mode';

  final SharedPreferences? _prefs;
  AppStyle _style;
  ThemeMode _mode;

  AppStyle get style => _style;
  ThemeMode get mode => _mode;

  /// Reads the saved choice. Unknown or missing values give the defaults (Bayt, follow the phone).
  static Future<StyleSettings> load() async {
    final prefs = await SharedPreferences.getInstance();
    return StyleSettings(
      initialStyle: AppStyle.values.asNameMap()[prefs.getString(_styleKey)] ?? AppStyle.bayt,
      initialMode: ThemeMode.values.asNameMap()[prefs.getString(_modeKey)] ?? ThemeMode.system,
      store: prefs,
    );
  }

  void setStyle(AppStyle style) {
    if (style == _style) return;
    _style = style;
    _prefs?.setString(_styleKey, style.name);
    notifyListeners();
  }

  void setMode(ThemeMode mode) {
    if (mode == _mode) return;
    _mode = mode;
    _prefs?.setString(_modeKey, mode.name);
    notifyListeners();
  }
}
