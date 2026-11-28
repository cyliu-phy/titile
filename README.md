# Kegels for Android

Follow a guided Kegel session at your own pace, see your progress, and set reminders that fit your day. Training history and preferences are stored on your device.

**[Download the latest APK](https://github.com/cyliu-phy/titile/releases/latest)** from GitHub Releases. Requires Android 12 or newer.

## What you can do

- **Train with a visual guide.** Start from the home screen, get ready with a three-second countdown, then follow the full-screen relax and contract cues. The ring shows how far you are through each phase.
- **Set your own pace.** Choose 10–120 reps per minute and 10–300 reps per session. Pause and pick up in the same phase, or finish early and save what you completed.
- **See progress over time.** Check your daily totals, streak, activity calendar, weekly trend, hourly distribution, and achievements.
- **Start reminders when it suits you.** Set a daily start time, a repeat interval, and quiet hours. Choose a silent notification, vibration, sound, or an Android heads-up banner.
- **Manage your data and language.** Switch between English and Simplified Chinese. Export training history as CSV, or back it up and restore it in the app.

## Screenshots

| Home | Guided training | Progress | Settings |
| --- | --- | --- | --- |
| <img src="docs/screenshots/home.png" alt="Home with a start button, daily total, and next reminder" width="190"> | <img src="docs/screenshots/training.png" alt="Full-screen relax phase with the animated flower and progress ring" width="190"> | <img src="docs/screenshots/progress.png" alt="Progress with an activity calendar and expandable charts" width="190"> | <img src="docs/screenshots/settings.png" alt="Settings with entries for reminders, training, language, and data management" width="190"> |

## For developers

The app uses Kotlin, Jetpack Compose and Material 3, with Hilt for dependency injection, Room for session history, DataStore for preferences, and WorkManager for reminders. See the [UI design guidelines](docs/ui-design-guidelines.md) for interaction and visual conventions.

### Build and test

Use JDK 21, Android SDK Platform 36, and Android SDK Build Tools 35.0.0. Set `JAVA_HOME` and `ANDROID_HOME`, then use the Gradle Wrapper.

```bash
bash gradlew :app:assembleDebug :app:testDebugUnitTest
bash gradlew :app:assembleRelease
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. The local Release APK is unsigned by default. To sign it, provide a keystore and its credentials through the environment.

```bash
export KEYSTORE_PATH=/path/to/release.keystore
export SIGNING_STORE_PASSWORD=your_store_password
export SIGNING_KEY_ALIAS=your_key_alias
export SIGNING_KEY_PASSWORD=your_key_password
bash gradlew :app:assembleRelease
```

### GitHub Actions and releases

Pushes to `main` build a signed Release APK and upload it to the workflow run’s **Artifacts**. You can also run **Build & Release APK** manually from the Actions tab. Pushing a new version tag publishes the signed APK to **Releases**.

```bash
git tag v1.2.3
git push origin v1.2.3
```

Version tags use `vMAJOR.MINOR.PATCH`, with minor and patch values below 100. Builds from `main` use the nearest version tag’s version code and append the short commit SHA to the display version.

| Repository secret | Purpose |
| --- | --- |
| `KEYSTORE_BASE64` | Base64-encoded release keystore |
| `STORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Alias of the signing key |
| `KEY_PASSWORD` | Signing key password |

## License

MIT
