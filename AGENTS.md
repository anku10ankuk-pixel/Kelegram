# Repository guide

Kelegram is a single-module Android app (Kotlin + Jetpack Compose, Telegram-inspired UI) that works fully offline.

## Commands

```bash
export ANDROID_HOME=/path/to/android-sdk   # platform 35 and build-tools 35 are required
./gradlew assembleDebug                    # debug APK -> app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest                # JVM tests (JUnit 4, Robolectric, Compose UI tests)
./gradlew lintDebug                        # Android lint, fails on errors
```

Always run `testDebugUnitTest` and `lintDebug` before pushing; CI runs both.

## Architecture

- `data/local` holds Room entities, DAOs, converters and the `ChatSummary` projection used by the chat list.
  `AppDatabase` is a singleton; the Room schema is exported to `app/schemas`.
- `data/repository/MessengerRepository` is the only writer of the database. It seeds localized demo content when
  the owner profile is created and snapshots author names into messages so history survives persona edits.
- `data/settings` stores the app language and theme in DataStore.
- `ui/KelegramRoot` resolves the theme and provides a localized `Context`/`Configuration`, which is how the
  in-app language switcher applies instantly. Do not rely on activity recreation for localization.
- `ui/screens` contains one ViewModel per screen, created with `viewModelFactory` from `ServiceLocator`.
- `core/ServiceLocator` is a minimal manual dependency graph initialized in `KelegramApplication`.

## Conventions

- All code, comments, commit messages and documentation are written in English.
- Every chat, channel and message surface must keep the `SimulationBadge` visible. This is a product requirement,
  not decoration.
- Strings live in `values`, `values-uk` and `values-ru`; keep the three files in sync and use `plurals` for counts.
- UI code uses Material 3 with the custom palette in `ui/theme`; prefer existing components in `ui/components`.
- Tests must exercise real code paths. Room and Compose tests run on the JVM through Robolectric.
