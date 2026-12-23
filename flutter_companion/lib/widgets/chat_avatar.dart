import 'package:material_ui/material_ui.dart';

/// Round avatar for a chat, the same as in La Familia: saffron with a group icon for groups,
/// soft terracotta with the first letter for one person.
class ChatAvatar extends StatelessWidget {
  const ChatAvatar({super.key, required this.title, this.isGroup = false, this.size = 48});

  final String title;
  final bool isGroup;
  final double size;

  @override
  Widget build(BuildContext context) {
    final colors = Theme.of(context).colorScheme;
    final initial = title.isEmpty ? '?' : title.characters.first.toUpperCase();
    return CircleAvatar(
      radius: size / 2,
      backgroundColor: isGroup ? colors.tertiaryContainer : colors.primaryContainer,
      foregroundColor: isGroup ? colors.onTertiaryContainer : colors.onPrimaryContainer,
      child: isGroup
          ? Icon(Icons.group, size: size * 0.5)
          : Text(
              initial,
              style: TextStyle(fontSize: size * 0.4, fontWeight: FontWeight.w600),
            ),
    );
  }
}
