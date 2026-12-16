# Integration checklist (Member 6)

## Before merging any branch into master
- [ ] Pull request opened, one teammate reviewed it
- [ ] Android CI is green on the pull request
- [ ] No API key in the code (search the repo for GEMINI and AIza)
- [ ] `local.properties` is not in the commit
- [ ] If app/build.gradle.kts changed, Member 5 and Member 6 agree on it

## Order to merge the open branches
1. feature/unit-tests (Member 5) - not merged yet, adds the test dependencies
2. feature/ui-tests (Member 6) - needs the dependency lines from 1 in the same file
3. Anything else still open (check the Pull requests tab)

## Final build check (do it on a fresh clone)
- [ ] `git clone` the repo into a new folder, open it in Android Studio, sync Gradle
- [ ] App runs on the emulator
- [ ] `./gradlew testDebugUnitTest` passes
- [ ] `./gradlew connectedDebugAndroidTest` passes on the emulator
- [ ] Flutter: `flutter pub get` and `flutter run` work in flutter_app
- [ ] README is updated and the CI badge shows

## Manual run through (same as TEST_CHECKLIST.md)
- [ ] Add, edit, delete a recipe
- [ ] Search, favorite, share
- [ ] Dark mode stays on after closing the app
- [ ] Assistant: one demo scenario works end to end, delete asks for confirmation
- [ ] Flutter app shows the same three seed recipes

## Things I noticed in the repo while preparing this
Please confirm each one before the discussion.

1. Home empty state probably never shows. In `screen_home.xml` the include has
   `android:id="@+id/incEmptyState"`, which replaces the inner id `layoutEmptyState`.
   `HomeScreen.kt` looks up `R.id.layoutEmptyState`, gets null and skips the update.
   Fix: use `R.id.incEmptyState` in `HomeScreen.kt`, or remove the id from the include.
   To test it: search for "zzz" on Home. A message should appear.
2. `flutter_app/README.md` is still the default Flutter text. Member 4 owns the run instructions.
3. `feature/unit-tests` is pushed but not merged into master.
4. The Detail screen top bar may look too tall because the nav graph already wraps screens in a Scaffold. Check it on the emulator.

## Bug list
| # | Screen | What happened | Owner | Fixed? |
|---|--------|---------------|-------|--------|
| 1 | Home | Empty state never shows (see above) | Member 4 / Member 1 | |
