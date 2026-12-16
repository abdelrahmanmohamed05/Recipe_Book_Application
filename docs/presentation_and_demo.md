# Presentation order and demo plan

About 2 minutes per member, around 15 minutes in total. The order follows the app:
what already exists, then the agent, then Flutter, then tests.

| # | Who | What to cover | Show |
|---|-----|---------------|------|
| 1 | Member 6 | What the app is, Phase I recap, how Phase II fits, CI badge | Home screen, GitHub Actions |
| 2 | Member 1 | Agent core: LLM client, agent loop, max-iterations guard, key kept out of Git | AgentLoop code |
| 3 | Member 2 | Tools and chat screen, confirmation before delete | Assistant demo (script below) |
| 4 | Member 3 | Flutter project, database, Home and Favorites | Flutter app running |
| 5 | Member 4 | Flutter detail, form, settings, parity with Android | Flutter detail and dark mode |
| 6 | Member 5 | Unit tests with JUnit and Mockito | Test run, green results |
| 7 | Member 6 | Room tests, UI tests, CI, integration | AppFlowTest running on the emulator |

Member 6 speaks first and last: the introduction and the wrap up.

## Member 6 talking points (my part)
- RecipeDaoTest uses an in-memory Room database, so tests never touch real data and start clean each time.
- It checks insert, read, update, delete, search, favorites, and that deleting a recipe also removes its ingredients and steps.
- AppFlowTest launches the real app and clicks through it. Espresso handles the XML screens (Home list, search box), Compose test handles the Compose screens (form, detail, settings).
- GitHub Actions builds the app and runs unit tests on every push, so a broken merge shows up as a red badge.
- Instrumented tests need an emulator, so on CI they are only compiled, not run.
- Integration: merged branches in order, checked a fresh clone, wrote the README.

## Demo script (about 4 minutes, one take)
1. Home: three seed recipes, type "Pancakes" in search, clear it.
2. Favorite Greek Salad, open the Favorites tab, it is there.
3. Open Koshari: ingredients, steps, tap Share and show the share sheet.
4. Add a recipe from the + button: leave the title empty and save (error shows), then fill it in and save.
5. Delete the new recipe from its Detail screen (dialog, confirm).
6. Settings: turn on dark mode, close and reopen the app, it stays on.
7. Assistant tab: "Add a pasta recipe and mark it favorite", then the delete confirmation.
8. Flutter app: Home, detail, dark mode.
9. Terminal or Android Studio: run the instrumented tests, show them passing.

## Screenshots to take (emulator, light mode unless noted)
1. Home with the three recipes
2. Home after searching
3. Favorites with one recipe
4. Recipe detail
5. Share sheet
6. Add recipe form with the "Title is required" error
7. Settings with dark mode on, and Home in dark mode
8. Assistant chat with a reply
9. Assistant delete confirmation dialog
10. Flutter Home
11. Flutter detail
12. GitHub Actions run with a green tick
13. Instrumented tests passing in Android Studio

Screen recording: the emulator toolbar has a record button (the three dots menu, then Screen record), or use the phone's built-in recorder.
