# La Familia companion (Flutter)

A small Flutter app that signs in to the same Firebase project as the La Familia Android app
and shows your conversations and messages live (read-only).

## Run it
1. Install Flutter, the Firebase CLI (`npm install -g firebase-tools`, then `firebase login`)
   and FlutterFire (`dart pub global activate flutterfire_cli`).
2. In this folder, connect it to our Firebase project (creates `lib/firebase_options.dart`,
   which is kept off GitHub like `google-services.json`):
   ```bash
   flutterfire configure --project=la-familia-d03a0 --platforms=android,ios
   ```
3. `flutter pub get`, then `flutter run`. Sign in with your La Familia account.

## Tests
`flutter test` runs the widget tests. They use a fake chat source, so they need no Firebase.
