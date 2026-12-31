# Updating Annapurna without losing data

Annapurna has one stable Android package name (applicationId):

`io.github.shashanks1011.annapurna`

Every build type uses that same package name, with no suffix. A release APK
signed with the release key therefore installs **over** the existing app as an
update and keeps its recipes and settings. `versionCode` only ever increases,
and CI (`.github/workflows/application-id-guard.yml`) fails if the
applicationId changes, if any build type adds a suffix, or if `versionCode`
goes below its floor. The release workflow also verifies that every APK it
publishes has this package name and that all APKs share one signing
certificate SHA-256 fingerprint.

## Which file to download

Download **`Annapurna-universal.apk`** from the latest GitHub Release. It works
on every phone. The per-architecture files (`Annapurna-arm64-v8a.apk`,
`Annapurna-armeabi-v7a.apk`, `Annapurna-x86_64.apk`, `Annapurna-x86.apk`) are
the same app for specific CPUs; you do not need more than one of them, and
installing a second one updates the same app rather than adding another.
Do not install debug artifacts from GitHub Actions as your everyday app:
they are signed with a debug key, so they cannot update the release app.

## If you already have two Annapurnas

Older builds used different package names (`com.example.annapurna`, and
`io.github.shashanks1011.annapurna.debug` for debug builds). Android treats
each package name as a separate app with separate data, and data cannot move
automatically between them. Do **not** delete the older app first — deleting
it deletes its data. Instead:

1. Open the older Annapurna that holds your recipes.
2. Go to **Settings** and use the backup export (**Export full backup**) to
   save the backup ZIP/JSON file somewhere you can find it (for example
   Downloads). If both apps hold recipes, export from each one.
3. Install `Annapurna-universal.apk` from the latest release. If it asks to
   update the existing app, accept — that keeps that app's data.
4. Open the updated Annapurna, go to **Settings**, and restore/import the
   backup file you exported in step 2.
5. Check your recipes, meal plans, and groceries are present.
6. Only then uninstall the older/duplicate Annapurna.

From then on, install each new release APK over the existing app; do not
uninstall first, or Android will delete the app's data.
