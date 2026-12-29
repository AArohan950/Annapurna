# Developer Setup Guide

This guide takes a new contributor from a clean machine to a running debug
build of Annapurna, with the unit tests and lint checks passing. For the
contribution rules themselves (claiming an issue, translation parity, pull
request expectations), read [CONTRIBUTING.md](../CONTRIBUTING.md).

## Prerequisites

- **Android Studio** (Koala, Ladybug, Meerkat, or newer)
- **JDK 17 or newer** - the project compiles Java 11 bytecode through the
  Gradle toolchain, so any recent JDK works for building. Android Studio
  ships with a bundled JDK you can use.
- **Android SDK Platform 37** - `app/build.gradle.kts` sets
  `compileSdk = 37` and `targetSdk = 37`, with `minSdk = 24`, so the app
  itself runs on Android 7.0 and newer.
- **Git**

You do not need to install Gradle separately. The repository includes the
Gradle wrapper (`gradlew` on macOS/Linux, `gradlew.bat` on Windows), and
every command below uses it so you build with the same Gradle version as CI.

## 1. Clone the repository

```bash
git clone https://github.com/ShashankS1011/Annapurna.git
cd Annapurna
```

If you plan to open a pull request, fork the repository first and clone your
fork instead, then add the original as the `upstream` remote:

```bash
git clone https://github.com/<your-username>/Annapurna.git
cd Annapurna
git remote add upstream https://github.com/ShashankS1011/Annapurna.git
```

## 2. Open the project in Android Studio

1. Start Android Studio and choose **Open**.
2. Select the `Annapurna` folder you just cloned (the folder containing
   `settings.gradle.kts`).
3. Wait for the first Gradle sync to finish. It downloads the Android Gradle
   Plugin and the app dependencies, so it can take a few minutes on a slow
   connection.
4. If Android Studio reports a missing SDK platform, open
   **Tools > SDK Manager**, install **Android SDK Platform 37** under
   **SDK Platforms**, and sync again. The SDK location is stored in
   `local.properties`, which is not committed.

## 3. Run the unit tests

The local JVM unit tests need no emulator or device:

```bash
./gradlew testDebugUnitTest
```

On Windows, use `gradlew.bat testDebugUnitTest` instead. The same applies to
every `./gradlew` command in this guide.

## 4. Run Android Lint

Lint must pass with 0 errors and 0 warnings before a pull request is merged:

```bash
./gradlew lintDebug
```

## 5. Build a debug APK

```bash
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`. You can install it on a
connected device or a running emulator with:

```bash
./gradlew installDebug
```

## 6. Set up an emulator

1. In Android Studio, open **Tools > Device Manager** and choose
   **Create Virtual Device**.
2. Pick a phone profile, then a system image. Any API level from 24 (the
   app's `minSdk`) upward works; a recent image such as API 35 matches what
   CI uses for instrumented tests.
3. Finish the wizard, start the emulator, and press **Run** in Android
   Studio, or run `./gradlew installDebug` from the terminal.

To run the instrumented tests on the emulator:

```bash
./gradlew connectedDebugAndroidTest
```

## 7. Before opening a pull request

Run the same checks CI runs:

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
python scripts/run_all_audits.py
```

If your change adds or edits user-visible strings, also check translation
parity across all supported locales:

```bash
python scripts/check_translations.py
python scripts/validate_format_specifiers.py
```

Then read the claiming and pull request sections of
[CONTRIBUTING.md](../CONTRIBUTING.md) before pushing your branch.

## Troubleshooting

- **Gradle sync fails with an SDK location error:** create `local.properties`
  in the project root with `sdk.dir=<path to your Android SDK>`, or let
  Android Studio generate it by opening the project once.
- **`compileSdk 37` not found:** install Android SDK Platform 37 from the
  SDK Manager as described in step 2.
- **Wrong Java version errors:** point Android Studio at a JDK 17 or newer
  under **Settings > Build, Execution, Deployment > Build Tools > Gradle >
  Gradle JDK**, and check `java -version` in the terminal you run
  `./gradlew` from.
- **First build is slow:** the first sync and build download dependencies
  and compile every module. Later builds reuse the Gradle cache and are
  much faster.
