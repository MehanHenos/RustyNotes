# Lightweight Notes App for Xiaomi Pad 8 - Design

## Intent and why
A small handwriting note-taking app for a Xiaomi Pad 8 used with the Xiaomi Focus Pen (the 3-button one). The owner takes plain notes and finds GoodNotes drains the battery. Success means a full day of note-taking with noticeably less battery use than GoodNotes.

## Goals
- Very low battery use.
- Notes saved on local storage only.
- Pen drawing, color picker, eraser, undo.
- Palm rejection: pen draws, fingers scroll/zoom.
- The pen's Primary and Secondary buttons mapped to actions the owner chooses (default: Primary = eraser, Secondary = undo; the owner's guess, to confirm).
- Source on GitHub; GitHub Actions builds the APK.

## Daily-use features (version 1, owner approved)
- Resume: app opens straight to the last note and page.
- Autosave every few seconds and whenever the app is left.
- Quick new note: one large button, ready to write immediately.
- Simple folders (e.g. one per subject) and title search.
- Pen memory: each pen button remembers its last color and thickness; a row of 3 to 5 favorite colors.
- Themes: dark and warm paper. Offered for comfort; the Pad 8 screen is LCD, so battery savings from dark mode are small.
- Page styles per note: blank, lined, grid.
- Later, not version 1: PDF/image export, zoom-and-write, backup to a chosen folder.

## Non-goals
- Cloud sync, accounts, handwriting recognition, shapes, audio, templates, collaboration.
- Replacing the Focus button (tied to camera/laser pointer by Xiaomi).

## Anti-goals
- Anything that keeps the screen or GPU busy while idle (animations, background services, sync).
- A design that only works if the pen buttons reach the app.

## Approaches considered
- A. Native Android, Kotlin, plain canvas drawing. Chosen. Lowest battery, most direct pen and button access, simple GitHub build.
- B. Flutter. Rejected: always-on rendering engine, less direct pen button access.
- C. Web app in an APK wrapper. Rejected: highest battery use, worst ink lag, unreliable button access.
- Rust was discussed and rejected for version 1: no real battery gain, extra build complexity, buttons still go through Android APIs.

## Decisions (owner's)
- Kotlin native, local storage, basic tools only, button mapping, GitHub-built APK.

## Calls I made (owner can change)
- Redraw only on pen input; no animations or background work.
- Pen-only drawing with finger scroll/zoom, plus a toggle to disable finger input.
- Notes saved as small stroke files in app storage; PDF/image export later if wanted.
- Buttons mapped in a simple settings screen; choices: eraser, undo, redo, pen, next color.
- On-screen floating toolbar as the always-available fallback.

## Biggest risk and how we handle it
Xiaomi gives the buttons system jobs (Primary opens Mi Canvas, Secondary takes a screenshot), so the press may not reach the app. Step one is a tiny test build that logs every pen event while pressing each button. If the presses reach the app, mapping works as planned. If not, the on-screen toolbar is the fallback, and the owner can try turning off the Xiaomi shortcuts in Settings.

## Left to the builder
Project structure, stroke file format, color picker design, storage folder, app name and icon, release signing and GitHub Actions workflow details.
