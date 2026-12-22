import 'package:flutter/services.dart';

import '../theme.dart';

/// Switches the home-screen icon to the chosen style. Android does the work (MainActivity turns on
/// that style's launcher alias); here we only tell it which style. Android may take a few seconds
/// to show the new icon.
class AppIcon {
  static const _channel = MethodChannel('lafamilia/icon');

  static Future<void> set(AppStyle style) async {
    try {
      await _channel.invokeMethod<void>('set', {'style': style.name});
    } on MissingPluginException {
      // Tests and platforms without the Android side: nothing to switch.
    } on PlatformException {
      // The icon is a nice touch, never a reason to break the app.
    }
  }
}
