# PrayerFirst

Prayer times and Hijri calendar for Android, written in Kotlin with Jetpack Compose and Material 3 Expressive. Prayer times use the [PrayTimes.org](https://praytimes.org) v3.2 algorithm.

It is free and open source, with no ads and no account. Prayer times are worked out on the phone, and the app does not even ask for access to the internet.

<p>
  <img src="docs/screenshots/today.webp" width="24%" alt="Today: time left until Maghrib and the times of all prayers">
  <img src="docs/screenshots/sheet.webp" width="24%" alt="Notifications for one prayer: before it starts, when it starts and before it ends">
  <img src="docs/screenshots/calendar.webp" width="24%" alt="Hijri calendar with Gregorian dates and upcoming events">
  <img src="docs/screenshots/qibla.webp" width="24%" alt="Qibla compass">
</p>

## Requirements

- Android SDK with `platforms;android-37.2` and `build-tools;37.0.0`. Point Gradle at it with `sdk.dir=/path/to/Android/Sdk` in `local.properties` (gitignored), or set `ANDROID_HOME`.
- Any JDK 17+ to launch `./gradlew`. The Gradle daemon itself runs on JDK 21, which Gradle downloads into `~/.gradle/jdks` on first use (see `gradle/gradle-daemon-jvm.properties`). Nothing else to install.

## Build

```sh
./gradlew :app:assembleDebug      # debug APK in app/build/outputs/apk/debug
./gradlew test                    # JVM unit tests for all modules
./gradlew :app:assembleRelease    # R8-minified release APK, signed with the release key
./gradlew :app:lintDebug
./gradlew :app:generateReleaseBaselineProfile   # needs a connected API 33+ device or emulator
```

The generated baseline and startup profiles are committed under `app/src/release/generated/baselineProfiles`. Regenerate them after changing startup or the main screens; the generator in `baselineprofile/` walks through onboarding with "Dhaka" when the app has no data.

## Release signing

Release builds are signed with the key named by these properties in `~/.gradle/gradle.properties` (never commit them):

```properties
PRAYERFIRST_KEYSTORE_FILE=/path/to/prayerfirst-release.jks
PRAYERFIRST_KEY_ALIAS=prayerfirst
PRAYERFIRST_KEYSTORE_PASSWORD=...
```

Without them the release build falls back to debug signing. Such an APK can't be installed over a copy signed with the release key. Bump `versionCode` in `app/build.gradle.kts` for every APK you hand out, so it installs as an update.

## Modules

```
core/prayer   Pure Kotlin/JVM: prayer time engine, Hijri calendar, Qibla. No Android deps.
              reference/praytime.js is the upstream algorithm, used to generate golden test data.
app           Android app (minSdk 31, targetSdk 37).
  data/       UserSettings, SettingsRepository (DataStore), PrayerRepository.
  platform/   Location, geocoding, reminder alarms, widget updates: interfaces + implementations.
  ui/         Compose screens, navigation, components; ui/theme holds PrayerFirstTheme.
  widget/     Glance home screen widget.
baselineprofile   Macrobenchmark generator for the app's baseline and startup profiles.
```

Dependencies are wired by hand in `AppContainer`, created lazily by `PrayerFirstApplication`. Reach it from any `Context` with `context.appContainer`.

Versions live in `gradle/libs.versions.toml`.

## License

PrayerFirst is free software under the GNU General Public License, [version 3](LICENSE) or later.

It includes work by others under their own licenses:

- The prayer time algorithm is ported from [PrayTime](https://praytimes.org) by Hamid Zarrabi-Zadeh, [MIT](core/prayer/reference/LICENSE).
- The city list comes from [GeoNames](https://www.geonames.org), [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
- The font is Google Sans Flex, [SIL Open Font License 1.1](app/src/main/res/raw/license_google_sans_flex.txt).
