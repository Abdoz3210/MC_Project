# La Familia Board (Flutter)

The family board that goes with the La Familia Android app. It signs in to the same Firebase
project and keeps what a family usually loses in the chat:

- **Notes**: the wifi password, the plumber's number, "keys are with the neighbour".
- **Shopping**: one shared list; anyone can tick an item when it is bought.
- **Events**: birthdays, appointments and visits, soonest first.

Each item is shared with the members of one La Familia chat, so everyone in that chat sees it live.
A second tab shows the chats themselves (read-only).

## How it connects to La Familia

```
La Familia (Android)                         La Familia Board (Flutter)
long-press a message                          MainActivity.kt
  "Add to family board"  ── explicit ──────▶  ACTION_SEND text/plain + chat id
                             ACTION_SEND        │  MethodChannel "lafamilia/share"
Settings                                        ▼
  "Open family board"    ── MAIN/LAUNCHER ─▶  Add-to-board sheet (kind guessed: "buy milk" → Shopping)
                                                │
                                                ▼
                                        Firestore board/{id}  ◀── live for every member
```

The board also accepts text shared from any other app (WhatsApp, Notes, ...).
If the board is not installed, La Familia says so instead of failing.

## Run it
1. Install Flutter, the Firebase CLI (`npm install -g firebase-tools`, then `firebase login`)
   and FlutterFire (`dart pub global activate flutterfire_cli`).
2. In this folder, connect it to our Firebase project (creates `lib/firebase_options.dart`,
   which is kept off GitHub like `google-services.json`):
   ```bash
   flutterfire configure --project=la-familia-d03a0 --platforms=android,ios
   ```
3. Publish the updated rules in `../docs/firestore.rules` (Firebase console → Firestore → Rules),
   otherwise the board cannot read or write `board/`.
4. `flutter pub get`, then `flutter run`. Sign in with your La Familia account.

## Code
- `lib/data/board_rules.dart`: pure rules (guess the list, clean the text, sort, who may delete).
- `lib/data/board_source.dart`: Firestore access behind an interface, so tests use a fake.
- `lib/data/share_inbox.dart` + `android/.../MainActivity.kt`: receive shared text.
- `lib/screens/board_screen.dart`, `add_item_sheet.dart`, `home_shell.dart`: the UI.

## Tests
`flutter test` runs the rule tests and the widget tests. They use fakes, so they need no Firebase.
