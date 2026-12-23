import 'package:material_ui/material_ui.dart';

import '../theme.dart';

/// The Board app logo (same drawing as the launcher icon): two notes and a ticked list on olive.
class BoardLogo extends StatelessWidget {
  const BoardLogo({super.key, this.size = 96});

  final double size;

  @override
  Widget build(BuildContext context) {
    final k = size / 96;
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
          color: FamilyColors.secondaryLight,
          borderRadius: BorderRadius.circular(26 * k),
          boxShadow: const [BoxShadow(color: Color(0x33000000), blurRadius: 10, offset: Offset(0, 4))],
        ),
        child: Column(
          children: [
            Row(
              children: [
                block(24, 24, FamilyColors.cardLight),
                SizedBox(width: 4 * k),
                block(24, 24, FamilyColors.saffron),
              ],
            ),
            SizedBox(height: 4 * k),
            Container(
              width: 52 * k,
              height: 24 * k,
              alignment: AlignmentDirectional.centerStart,
              padding: EdgeInsetsDirectional.only(start: 5 * k),
              decoration: BoxDecoration(
                color: FamilyColors.cardLight.withValues(alpha: 0.85),
                borderRadius: BorderRadius.circular(5 * k),
              ),
              child: Icon(Icons.check_rounded, size: 18 * k, color: FamilyColors.secondaryLight),
            ),
          ],
        ),
      ),
    );
  }
}
