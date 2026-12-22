import 'package:material_ui/material_ui.dart';

import '../theme.dart';

/// The logo of each style: background, the two notes, and the corner of the badge.
/// Same colours as that style's launcher icon (android/app/src/main/res/drawable/ic_launcher_*).
const _logos = <AppStyle, (Color, Color, Color, double)>{
  AppStyle.bayt: (FamilyColors.secondaryLight, FamilyColors.cardLight, FamilyColors.saffron, 26),
  AppStyle.nile: (Color(0xFF5C8DF6), Color(0xFF132B3B), Color(0xFFE8B44C), 24),
  AppStyle.circle: (Color(0xFF2F80ED), Color(0xFFFFFFFF), Color(0xFFFFC83D), 30),
  AppStyle.ink: (Color(0xFF1E6B4F), Color(0xFFFFFFFF), Color(0xFFC9E4D6), 22),
};

/// The Board app logo (same drawing as the launcher icon): two notes and a ticked list,
/// in the colours of the chosen style.
class BoardLogo extends StatelessWidget {
  const BoardLogo({super.key, this.size = 96});

  final double size;

  @override
  Widget build(BuildContext context) {
    final k = size / 96;
    final (bg, paper, accent, corner) = _logos[StyleExtras.of(context).style]!;
    Widget block(double w, double h, Color color) => Container(
      width: w * k,
      height: h * k,
      decoration: BoxDecoration(color: color, borderRadius: BorderRadius.circular(5 * k)),
    );
    return ExcludeSemantics(
      child: Container(
        width: size,
        height: size,
        padding: EdgeInsets.all(22 * k),
        decoration: BoxDecoration(
          color: bg,
          borderRadius: BorderRadius.circular(corner * k),
          boxShadow: const [BoxShadow(color: Color(0x33000000), blurRadius: 10, offset: Offset(0, 4))],
        ),
        child: Column(
          children: [
            Row(
              children: [
                block(24, 24, paper),
                SizedBox(width: 4 * k),
                block(24, 24, accent),
              ],
            ),
            SizedBox(height: 4 * k),
            Container(
              width: 52 * k,
              height: 24 * k,
              alignment: AlignmentDirectional.centerStart,
              padding: EdgeInsetsDirectional.only(start: 5 * k),
              decoration: BoxDecoration(
                color: paper.withValues(alpha: 0.85),
                borderRadius: BorderRadius.circular(5 * k),
              ),
              child: Icon(Icons.check_rounded, size: 18 * k, color: bg),
            ),
          ],
        ),
      ),
    );
  }
}
