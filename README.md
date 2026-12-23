# Kelegram

![Build APK](https://github.com/anku10ankuk-pixel/Kelegram/actions/workflows/build-apk.yml/badge.svg)

Kelegram is a fully offline Android messenger written in Kotlin with Jetpack Compose, styled after Telegram.
It stores chats, channels, personas and messages in a local Room database, so every conversation works without
an internet connection, an account or a real phone number.

Every chat, channel and message thread created in the app is a **local simulation** and permanently carries a
visible badge next to its title: **Simulation**, **Підробка** or **Подделка**, depending on the active language.

## Features

- **Offline chats and channels** with local history, pinned items, unread counters, search and date separators.
- **Multi-persona messaging**: create any number of local personas and send messages on behalf of any member of a chat or channel.
- **Instant localization**: full English, Ukrainian and Russian UI with an in-app switcher in Settings, persisted with DataStore.
- **Virtual phone number generator**: random numbers for Ukraine, Russia, the United States, the United Kingdom and Poland, available on the setup screen and in Settings.
- **Profiles**: local owner profile with name, username, bio and phone number, editable at any time.
- **Appearance**: light, dark and system themes.
- **Transparency by design**: the simulation badge is rendered in the chat list, the conversation header, a permanent banner and every message bubble.
- **No permissions, no network, no tracking**: the app does not request internet access at all.

## Screens

| Screen | Purpose |
| --- | --- |
| Setup | Create the local profile and generate a virtual number |
| Chats | Chat and channel list with search, drawer navigation and a new-chat button |
| Conversation | Messages, day separators, sender switcher, simulation banner |
| New chat / channel | Title, description and member personas |
| Personas | Manage local identities that can author messages |
| Settings | Language, theme, virtual number, personas, local data and about |
| Profile | Edit the owner profile |
| About | Simulation notice and app information |

## Localization

The UI ships three complete resource sets and switches instantly, without restarting the activity:

| Language | Badge | Resource folder |
| --- | --- | --- |
| English | Simulation | `app/src/main/res/values` |
| Ukrainian | Підробка | `app/src/main/res/values-uk` |
| Russian | Подделка | `app/src/main/res/values-ru` |

The selected language is stored in DataStore and applied by providing a localized `Context` to the Compose tree,
so every `stringResource` call and every plural resolves in the chosen language immediately.

## Tech stack

- Kotlin 2.0 and Jetpack Compose (Material 3) with the Compose compiler plugin
- Room 2.6 with KSP for profiles, personas, chats, members and messages
- DataStore Preferences for language and theme
- Navigation Compose, Lifecycle ViewModels and Kotlin coroutines / Flow
- Gradle 8.10 with an AGP 8.7 Android project, `minSdk 26`, `targetSdk 35`

## Project structure

```
app/src/main/java/com/kelegram/messenger
├── KelegramApplication.kt        Application entry point, initializes the service locator
├── MainActivity.kt               Single activity, edge-to-edge Compose host
├── core/ServiceLocator.kt        Manual dependency graph
├── data
│   ├── local                     Room entities, DAOs, converters, database, chat list projection
│   ├── repository                All reads and writes for profiles, personas, chats and messages
│   └── settings                  App language, theme mode and DataStore preferences
├── ui
│   ├── KelegramRoot.kt           Localized context, theme and start destination
│   ├── components                Avatars, simulation badge, bubbles, composer, dialogs, settings rows
│   ├── navigation                Routes and NavHost
│   ├── screens                   Login, home, chat, new chat, personas, settings, profile, about
│   └── theme                     Telegram-inspired colors, typography and shapes
└── util                          Avatar palette, phone number generator, date formatting, locale helpers
```

## Build and run

Requirements: JDK 17 or newer and the Android SDK with platform 35.

```bash
# Debug APK
./gradlew assembleDebug

# Install on a connected device
./gradlew installDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
You can also open the project in Android Studio and run the `app` configuration.

## Tests

```bash
./gradlew testDebugUnitTest
```

The test suite covers the phone number generator, avatar initials, the Room repository (profile creation,
seeded simulation content, persona messaging, chat creation, cascading persona deletion, data clearing and
profile synchronization) and Compose localization smoke tests that verify the Ukrainian and Russian resources
are resolved through the in-app locale override.

## Continuous integration

`.github/workflows/build-apk.yml` runs on every push to `main`, on pull requests and on manual dispatch:

1. Set up JDK 17 and Gradle with dependency caching.
2. Run the unit tests.
3. Assemble the debug APK.
4. Upload `kelegram-debug.apk` as the `kelegram-debug-apk` workflow artifact.
5. On `main`, publish a GitHub Release that contains the same APK.

Download the latest build from the **Actions** tab (artifact of the newest run) or from the **Releases** page.

## Privacy and simulation notice

Kelegram never sends data anywhere. It has no network permission, no accounts and no analytics.
All profiles, personas, chats and messages are stored in a local database on the device and are removed when
the app data is cleared from Settings.

Every conversation is a simulation for local use only. No real phone numbers are contacted, no SMS is sent and
no message leaves the device. The simulation badge is part of the UI and cannot be disabled.

## Data model

- `profiles` — the single local owner profile.
- `personas` — local identities, including the owner persona, that can author messages.
- `chats` — chats and channels, always flagged as simulations.
- `chat_members` — many-to-many link between chats and personas.
- `messages` — message history with a snapshot of the author name and color.
