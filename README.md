# RustyNotes (Notes Lite)

A small handwriting notes app for the Xiaomi Pad 8 and Xiaomi Focus Pen, built to use very little
battery. Plain Kotlin, no cloud, no network permission. Notes are saved on the tablet.

## What it does
- Pen draws, fingers scroll and zoom (and can be switched off in Settings). Palm rests are ignored.
- Pen, eraser (removes whole strokes), undo and redo, favorite colors, a color picker, pen size.
- The pen's Primary and Secondary buttons trigger actions you choose in Settings
  (default: Primary = eraser on/off, Secondary = undo). The Focus button is left alone.
- Opens straight to your last note, autosaves a few seconds after you stop writing and when you leave.
- Folders and title search. Blank, lined or grid pages. Paper and dark themes.

## Getting the app onto the tablet
1. Open the **Actions** tab of this repository and pick the latest green run.
2. Download the **app-debug** artifact, unzip it and install `app-debug.apk` on the tablet
   (allow "install unknown apps" for the app you open it from).
3. Debug builds all use the same signing key, so a newer APK installs over the old one and keeps
   your notes. **Do not uninstall the app to update it: that deletes the notes** (they live in the
   app's private storage; export and backup are not built yet).

The install has two icons: **Notes Lite** (the app) and **Pen Probe**, a diagnostic screen that logs
every pen event. Open it, press each pen button while hovering and touching, tap "Copy log".
Xiaomi may use the buttons for itself (Primary opens Mi Canvas, Secondary takes a screenshot), so the
log tells us which presses actually reach an app.

## Releasing a signed APK
A pushed tag such as `v1.0.0` builds a signed APK and attaches it to a GitHub Release.
One-time setup:
1. Make a key (keep a backup of the file and passwords; losing it means future updates will not install
   over the old app):
   `keytool -genkeypair -v -keystore release.jks -alias notes -keyalg RSA -keysize 2048 -validity 10000`
2. In the repository go to Settings, Secrets and variables, Actions, and add:
   `KEYSTORE_BASE64` (output of `base64 -w0 release.jks`), `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
3. `git tag v1.0.0 && git push origin v1.0.0`.

A release-signed APK has a different signature than the debug one, so switching between them needs an
uninstall (and loses notes). Pick one for daily use.

## Layout
`app/src/main/java/com/notes/lite`: `model` (strokes, file format), `tools` (pen state, undo, eraser),
`pen` (button mapping, settings), `storage` (files, folders, autosave), `ui` (canvas, toolbar, screens),
`probe` (pen diagnostic). Plans and design: `docs/superpowers/`.
