# Kelegram

![Build APK](https://github.com/anku10ankuk-pixel/Kelegram/actions/workflows/build-apk.yml/badge.svg)

Kelegram is an offline-first Android messenger written in Kotlin with Jetpack Compose and styled after Telegram.
Chats, channels, personas and media live in a local Room database, and two phones can talk to each other
directly over Bluetooth and Wi-Fi Direct. No account, no server, no internet connection.

## Features

### Conversations
- Chats, group chats and channels with full local history, unread counters, pinned and muted rows and search.
- Folder tabs (All, Personal, Channels, Nearby) with animated transitions between them.
- Multi-persona messaging: create any number of local personas and send messages on behalf of any member of a
  chat or channel from the header menu.
- Replies with a quoted preview, swipe-to-reply on every bubble and Telegram-style delivery ticks
  (pending, sent, delivered, read).

### Media
- Photos and videos picked from the gallery, rendered as rounded Telegram bubbles.
- Files of any type, with name and size.
- Voice messages recorded with the microphone, drawn as a live waveform that fills while playing.
- Round video messages: a CameraX recorder with a circular preview and an ExoPlayer dialog for playback.

### Nearby transport
- Devices are discovered and connected with Google Nearby Connections, which uses Bluetooth and Wi-Fi Direct.
- Text, photos, videos, files, voice notes and roundels are transferred directly between phones.
- Delivery and read receipts, typing indicators and transfer progress travel over the same link.
- Every peer conversation is created automatically on first contact and appears in the Nearby folder.

### Appearance and localization
- Three palettes: Classic Light, Dark and Night Blue, with a live preview in Settings.
- Three wallpapers: Telegram doodles, plain and gradient.
- Full English, Ukrainian and Russian UI with an instant in-app switcher, persisted with DataStore.
- Virtual phone number generator for Ukraine, Russia, the United States, the United Kingdom and Poland.

## Screens

| Screen | Purpose |
| --- | --- |
| Setup | Create the local profile and generate a virtual number |
| Chats | Folder tabs, search, drawer and an expanding action button |
| Conversation | Messages, day separators, replies, media, voice notes, persona switcher |
| Nearby | Radar, discovered devices, connect and open chat |
| Round video | Camera recorder for circular video messages |
| New chat / channel | Title, description and member personas |
| Personas | Manage local identities that can author messages |
| Settings | Profile, theme, wallpaper, language, virtual number, nearby and data |
| Profile | Edit the owner profile and photo |
| About | What the app does and how it stores data |

## How the offline transport works

`p2p/NearbyP2PManager` wraps `play-services-nearby`: it advertises the device, discovers peers, accepts
connections and moves payloads. Control messages (hello, text, file metadata, acknowledgements, typing) are
small JSON payloads; media travels as file payloads. `p2p/P2PCoordinator` turns those events into database rows
and sends acknowledgements back, so the UI only ever observes Room flows.

Nothing is uploaded anywhere: the transport is direct, peer to peer, and only runs while the Nearby screen is
active in the app.

## Build

```bash
export ANDROID_HOME=/path/to/android-sdk   # platform 35 and build-tools 35
./gradlew assembleDebug                    # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest                # JVM tests (JUnit 4, Robolectric, Compose UI)
./gradlew lintDebug                        # Android lint, fails on errors
```

Requirements: JDK 17, Android SDK 35, Gradle wrapper 8.14.9 (bundled).

## Continuous integration

`.github/workflows/build-apk.yml` builds the debug APK on every push to `main`, uploads it as a workflow
artifact and attaches `kelegram-debug.apk` to a GitHub release.

## Architecture

```
app/src/main/java/com/kelegram/messenger
├── core/ServiceLocator.kt          manual dependency graph
├── data/local/                     Room entities, DAOs, converters, chat summaries
├── data/repository/                the only writer of the database
├── data/settings/                  DataStore preferences (language, theme, wallpaper)
├── media/                          media storage, voice recorder, playback
├── p2p/                            Nearby Connections transport and coordinator
├── ui/components/                  avatars, bubbles, composer, wallpaper, dialogs
├── ui/screens/                     one screen and one ViewModel per feature
└── ui/theme/                       three palettes and Material 3 theme
```

- `ui/KelegramRoot` resolves the palette and provides a localized `Context`/`Configuration`, which is how the
  in-app language switcher applies instantly without recreating the activity.
- Messages snapshot the author name and colour, so history survives persona edits and deletions.
- Room schema versions are exported to `app/schemas`.

## Privacy

- No internet permission is requested, so the app cannot reach a server even by accident.
- Bluetooth, Wi-Fi Direct, camera and microphone permissions are requested only when the matching feature is used.
- All data stays in the app's private storage and is removed by "Clear all local data" in Settings.

## License

Released for personal and educational use.
