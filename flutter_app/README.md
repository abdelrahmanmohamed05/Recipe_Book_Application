# Recipe Book Flutter

## Requirements

- Flutter SDK with Dart 3.12.2 or newer
- Android Studio or Xcode for a device or emulator

## Run

```sh
cd flutter_app
flutter pub get
flutter run
```

## Test and build

```sh
flutter test
flutter build apk
```

The app includes recipe browsing and favorites, recipe detail with sharing and
delete confirmation, add/edit with ingredient and step rows, and persistent
light/dark mode settings. Recipe fields, ingredients, steps, prep time, and
servings are stored in the local SQLite database.
