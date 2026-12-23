# Repository guide

Kelegram is a single-module Android app (Kotlin + Jetpack Compose, Telegram-inspired UI) with a local-first
database and a peer-to-peer transport over Nearby Connections.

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
  the owner profile is created and snapshots author names and colours into messages so history survives edits.
- `data/settings` stores language, theme and wallpaper in DataStore.
- `media/MediaStorage` copies picked or received files into app storage; `VoiceRecorder` and `VoicePlayback`
  handle voice notes.
- `p2p/NearbyP2PManager` wraps `play-services-nearby` (advertising, discovery, payloads).
  `p2p/P2PCoordinator` maps transport events to repository calls and sends receipts and typing events.
  `p2p/P2PProtocol` defines the JSON control messages.
- `ui/KelegramRoot` resolves the palette and provides a localized `Context`/`Configuration`, which is how the
  in-app language switcher applies instantly. Do not rely on activity recreation for localization.
- `ui/screens` contains one ViewModel per screen, created with `viewModelFactory` from `ServiceLocator`.
- `core/ServiceLocator` is a minimal manual dependency graph initialized in `KelegramApplication`.

## Conventions

- All code, comments, commit messages and documentation are written in English.
- Do not reintroduce simulation/disclaimer badges: the UI is meant to look and behave like Telegram.
- Strings live in `values`, `values-uk` and `values-ru`; keep the three files in sync.
- UI code uses Material 3 with the messenger palette in `ui/theme`; prefer existing components in `ui/components`.
- Tests must exercise real code paths. Room and Compose tests run on the JVM through Robolectric.
