# RustyNotes (Notes Lite)

A small handwriting notes app for the Xiaomi Pad 8 and Xiaomi Focus Pen, built to use very little
battery. Plain Kotlin, no cloud, no network permission. Notes are saved on the tablet.

## What it does
- Pen draws, fingers scroll and zoom (and can be switched off in Settings). Palm rests are ignored.
- Pen, eraser (removes whole strokes), undo and redo, favorite colors, a color picker, pen size.
- The two pen buttons trigger actions you choose in Settings. The Xiaomi Focus Pen sends them as
  Page Down (button A, default: eraser on/off) and Page Up (button B, default: undo) key presses,
  found with the Pen Probe; pens that report stylus buttons instead work too.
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
The probe showed the Focus Pen reports its buttons as Page Up / Page Down keys, which the app now handles.

## Getting the APK from a GitHub Release
Create a release on GitHub (Releases, Draft a new release, pick or type a tag such as `v1.0`,
Publish). A few minutes later the workflow attaches `NotesLite-<tag>.apk` to that release, ready to
download from the release page, no login zip needed.

- For a release that already exists (for example one made before this workflow): Actions tab, the
  **build** workflow, Run workflow, type the tag.
- With no signing secrets the APK is signed with the committed debug key, so it installs over the
  debug builds and keeps your notes. This is the default.
- Optional proper signing: make a key (`keytool -genkeypair -v -keystore release.jks -alias notes
  -keyalg RSA -keysize 2048 -validity 10000`, keep a backup) and add the repository secrets
  `KEYSTORE_BASE64` (`base64 -w0 release.jks`), `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
  Releases are then signed with it. That signature differs from the debug one, so switching means
  an uninstall, which deletes notes. Choose one before relying on the app.

## Layout
`app/src/main/java/com/notes/lite`: `model` (strokes, file format), `tools` (pen state, undo, eraser),
`pen` (button mapping, settings), `storage` (files, folders, autosave), `ui` (canvas, toolbar, screens),
`probe` (pen diagnostic). Plans and design: `docs/superpowers/`.
