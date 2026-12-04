# DriveOS

DriveOS is an Android launcher and in-car cockpit companion for phones, tablets and Android head units. It
provides a car-style home dashboard, a full-screen driving cluster with GPS speed, live OBD-II data, media
controls, weather, and a vehicle log, with extensive visual customization. It is built with Kotlin and
Jetpack Compose.

> **Status:** early release (`1.0`). Released under the [MIT License](LICENSE).

## Features

- **Two modes**
  - *Launcher mode*: DriveOS can be selected as the Android HOME app.
  - *Companion mode*: it also runs as a normal app from the launcher.
- **Home dashboard** with selectable instrument styles (Minimal, Classic Circular, Sport Bar), configurable
  layouts, and hosting of standard Android app widgets.
- **App drawer** listing installed launchable apps, plus four configurable quick-access shortcuts.
- **Driving cluster / cockpit mode**: GPS speedometer, compass, trip recording, and four gauge styles
  (Luxury, Sport, Minimal, Executive).
- **OBD-II (ELM327 over Bluetooth)**: connect to a paired adapter and read live RPM, speed, coolant
  temperature, engine load, throttle position, intake temperature and battery voltage; read and clear
  diagnostic trouble codes. Values a vehicle does not support are shown as unavailable.
- **Media controls** for other apps' active media sessions (title, artist, album art, transport controls).
  Requires granting Notification Access to DriveOS.
- **Weather** from [Open-Meteo](https://open-meteo.com/) (no API key), using device location or a searched
  place, with a local cache.
- **Vehicle log**: vehicle profiles, maintenance records and fuel refills, stored locally on the device.
- **Diagnostics** screen for head-unit hardware and system status, and a quick control center
  (Wi-Fi, Bluetooth and similar toggles).
- **Personalization**: visual themes (Sport, Luxury, Classic, Modern), Light / Dark / Night / Automatic
  appearance, accent colors, and background styles.

DriveOS contains no ads and no paywalled features.

## Technology stack

| Area | Libraries |
| --- | --- |
| Language / UI | Kotlin, Jetpack Compose, Material 3, Navigation Compose |
| Architecture | ViewModels, Kotlin Coroutines / Flow |
| Storage | Room (trips, vehicles, maintenance, fuel, weather cache), DataStore Preferences |
| Networking | Retrofit, OkHttp, Moshi |
| Location | Google Play Services Location (`play-services-location`) |
| Images | Coil |
| Build | Gradle (wrapper), Android Gradle Plugin, KSP, version catalog (`gradle/libs.versions.toml`) |
| Tests | JUnit 4, Robolectric, kotlinx-coroutines-test |

Exact versions are pinned in `gradle/libs.versions.toml` and `gradle/wrapper/gradle-wrapper.properties`.

## Requirements

- Android Studio recent enough to support the Android Gradle Plugin version in `gradle/libs.versions.toml`
- JDK 17 or newer (the JDK bundled with Android Studio is fine)
- Android SDK Platform 36 (installable from the SDK Manager)
- A device or emulator running Android 7.0 (API 24) or newer
- Internet access on first sync (Gradle wrapper, dependencies) and for weather at runtime

## Identity

| | |
| --- | --- |
| App name | DriveOS |
| Application ID | `com.samev1ultra.driveos` |
| Namespace / Kotlin package | `com.samev1ultra.driveos` |
| minSdk / targetSdk / compileSdk | 24 / 36 / 36 |

## Android Studio setup

1. Clone the repository.
2. In Android Studio choose **File ▸ Open** and select the project root.
3. Let Gradle sync finish (the Gradle wrapper downloads the required Gradle version automatically).
4. Select the `app` run configuration and run on a device or emulator.

No API keys or secrets are required to build or run a debug build.

## Building

From the project root:

```bash
./gradlew clean
./gradlew assembleDebug        # app/build/outputs/apk/debug/
./gradlew testDebugUnitTest    # unit tests (JVM / Robolectric)
./gradlew assembleRelease      # app/build/outputs/apk/release/
./gradlew bundleRelease        # app/build/outputs/bundle/release/ (Android App Bundle)
```

Debug builds are signed with the standard Android debug key automatically.

> Windows: this repository ships the Unix `gradlew` script. Run `./gradlew wrapper --gradle-version 9.3.1`
> once (e.g. in Git Bash/WSL) to generate `gradlew.bat`, or build from Android Studio.

### Release signing

Release signing credentials are supplied **only through environment variables**; nothing secret is stored in
the repository. See [`.env.example`](.env.example) for the template.

```bash
export KEYSTORE_PATH="/absolute/path/to/your-release-keystore.jks"
export STORE_PASSWORD="..."
export KEY_ALIAS="your-key-alias"
export KEY_PASSWORD="..."
./gradlew assembleRelease bundleRelease
```

If any of the four variables is unset, `assembleRelease` / `bundleRelease` still succeed but produce
**unsigned** outputs that you must sign yourself before distributing them.

To create a key: `keytool -genkeypair -v -keystore driveos-release.jks -alias driveos -keyalg RSA -keysize 2048 -validity 10000`.
Back the keystore up safely — you cannot publish updates without it. Never commit it.

## Permissions

DriveOS requests location (speed, compass, local weather), Bluetooth (ELM327 OBD-II adapters; the connect
permission is requested only when using OBD-II), and network state. Media controls use the Notification
Listener mechanism, which you enable manually in Android settings. Hardware features (GPS, Bluetooth, Wi-Fi)
are declared optional so the app can be installed on a wide range of devices.

## Known limitations

- Release builds currently have code shrinking (R8/minification) disabled.
- OBD-II support targets ELM327-compatible Bluetooth (classic) adapters; PID availability varies by vehicle.
- Navigation hands off to an external maps app via `geo:` intents; DriveOS does not include its own
  navigation engine.
- Media controls only work with apps that publish a standard Android media session.
- Widget hosting depends on the device's launcher/widget support and the user granting widget binding.
- The Room database is at schema version 1 and does not export schemas yet.

## License

MIT License. Copyright (c) 2026 samev1ultra. See [LICENSE](LICENSE).
