# Lightweight Notes App Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A battery-light handwriting notes app for a Xiaomi Pad 8 and Xiaomi Focus Pen, with mapped pen buttons, built into an APK by GitHub Actions.

**Architecture:** One Android app module in Kotlin with no cloud code. A custom `InkView` draws to an offscreen bitmap and redraws only on pen input. Pure-Kotlin classes (stroke model, file format, tool state, button mapping) hold all logic so JVM unit tests cover them in CI. The pen-button question is answered first by a throwaway probe screen.

**Tech Stack:** Kotlin, Android SDK, Gradle (Kotlin DSL), JUnit 4, GitHub Actions. No third-party UI or database libraries.

**Spec:** `notes-app-design.md`

## Global Constraints

- Native Android in Kotlin; no Flutter, web wrapper, or Rust.
- Local storage only: no network permission in the manifest, no sync, no accounts.
- Redraw only on pen input or user action; no animations, no background services, no wake locks.
- Pen draws; fingers scroll/zoom; a toggle disables finger input.
- Pen buttons: Primary and Secondary mappable; the Focus button is left alone.
- Button actions available: eraser, undo, redo, pen, next favorite color. Defaults (owner's guess, unconfirmed): Primary = eraser, Secondary = undo.
- Version 1 features: resume last note and page, autosave every few seconds and on leaving the app, quick-new-note button, folders, title search, per-button pen memory, 3 to 5 favorite colors, dark and warm paper themes, blank/lined/grid page styles.
- Not in version 1: PDF/image export, zoom-and-write, backup to a folder.
- Package `com.notes.lite`, minSdk 30, targetSdk 35 (builder's calls; the owner's Pad 8 is newer than both).

## Review Focus

- Pen lifts and lands rapidly or hovers: no stray dots or lost strokes.
- Palm resting on screen while writing: no marks, no accidental scroll.
- App killed or battery dies mid-stroke: the last autosaved state loads and the file is never corrupted.
- Note title with slashes, emoji, empty text, or duplicate names: saves and loads without clobbering another note.
- Very long note (thousands of strokes): undo, redraw, and save stay quick.

---

### Task 1: Project scaffold and CI

**Files:**
- Create: Gradle project files, `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/notes/lite/MainActivity.kt`, `.github/workflows/build.yml`, `.gitignore`
- Test: `app/src/test/java/com/notes/lite/SmokeTest.kt`

**Interfaces:**
- Produces: a buildable app named "Notes Lite" with one empty `MainActivity`; CI that runs `./gradlew testDebugUnitTest assembleDebug` on every push and uploads `app-debug.apk` as an artifact.

- [ ] **Step 1: Write `SmokeTest.testTrue` asserting `1 + 1 == 2`.**
- [ ] **Step 2: Create the project and workflow; the manifest declares no `INTERNET` permission.**
- [ ] **Step 3: Push; verify the GitHub Actions run is green and the APK artifact exists.**
- [ ] **Step 4: Commit** `add project scaffold and CI`.

### Task 2: Pen-event probe (throwaway diagnostic)

**Files:**
- Create: `app/src/main/java/com/notes/lite/probe/ProbeActivity.kt`
- Modify: `AndroidManifest.xml` (launcher activity = `ProbeActivity` for this build only)

**Interfaces:**
- Produces: a screen that appends one line to an on-screen log for every `MotionEvent` (touch, hover, generic motion) and `KeyEvent` with: action, `toolType`, `buttonState`, `actionButton`, `keyCode`, timestamp. A "Copy log" button puts the log on the clipboard.

- [ ] **Step 1: Implement `ProbeActivity` overriding `dispatchTouchEvent`, `dispatchGenericMotionEvent`, and `dispatchKeyEvent`.**
- [ ] **Step 2: Build via CI; owner installs the APK.**
- [ ] **Step 3: Owner presses Primary, Secondary, and Focus buttons while hovering and while touching, and sends the copied log.**
- [ ] **Step 4: Record the finding in `notes-app-design.md` under "Biggest risk": which presses reach the app (`BUTTON_STYLUS_PRIMARY` = 32, `BUTTON_STYLUS_SECONDARY` = 64) and which are swallowed.**
- [ ] **Step 5: Commit** `add pen probe and record findings`. Restore the launcher activity to `MainActivity` once Task 4 starts.

### Task 3: Stroke model and note file format

**Files:**
- Create: `app/src/main/java/com/notes/lite/model/Stroke.kt`, `Note.kt`, `NoteCodec.kt`
- Test: `app/src/test/java/com/notes/lite/model/NoteCodecTest.kt`

**Interfaces:**
- Produces:
  - `data class Point(val x: Float, val y: Float, val pressure: Float)`
  - `data class Stroke(val colorArgb: Int, val width: Float, val points: List<Point>)`
  - `enum class PageStyle { BLANK, LINED, GRID }`
  - `data class Note(val title: String, val pageStyle: PageStyle, val strokes: List<Stroke>)`
  - `object NoteCodec { fun encode(note: Note): ByteArray; fun decode(bytes: ByteArray): Note }` (binary, via `DataOutputStream`, magic bytes `INK1`).

- [ ] **Step 1: Write failing tests: `roundTripPreservesStrokes`, `emptyNoteRoundTrips`, `rejectsWrongMagic` (throws `IllegalArgumentException`), `truncatedFileThrowsNotCrashes`, `emojiAndEmptyTitleRoundTrip`.**
- [ ] **Step 2: Run `./gradlew testDebugUnitTest`; expected FAIL.**
- [ ] **Step 3: Implement the model and codec.**
- [ ] **Step 4: Run tests; expected PASS.**
- [ ] **Step 5: Commit** `add stroke model and file codec`.

### Task 4: Ink canvas with palm rejection

**Files:**
- Create: `app/src/main/java/com/notes/lite/ui/InkView.kt`, `app/src/main/java/com/notes/lite/ui/InputFilter.kt`
- Modify: `MainActivity.kt`
- Test: `app/src/test/java/com/notes/lite/ui/InputFilterTest.kt`

**Interfaces:**
- Consumes: `Stroke`, `Point` from Task 3.
- Produces:
  - `enum class Source { PEN, FINGER, ERASER_END }`
  - `class InputFilter { var fingersEnabled: Boolean; fun accept(source: Source, penHoveringOrDown: Boolean): Action }` with `enum class Action { DRAW, NAVIGATE, IGNORE }`.
  - `class InkView : View` with `var strokes: List<Stroke>`, `var onStrokeFinished: ((Stroke) -> Unit)?`, `fun setBrush(colorArgb: Int, width: Float)`.

- [ ] **Step 1: Write failing tests: `penDraws`, `fingerIgnoredWhilePenNearby`, `fingerNavigatesWhenPenAway`, `fingerIgnoredWhenToggledOff`.**
- [ ] **Step 2: Run; expected FAIL.**
- [ ] **Step 3: Implement `InputFilter`.**
- [ ] **Step 4: Implement `InkView`: draw to an offscreen `Bitmap`; call `invalidate()` only with the dirty rect of the newest segment; use historical points from `MotionEvent`; `ACTION_CANCEL` discards the stroke in progress.**
- [ ] **Step 5: Run tests; expected PASS. On the tablet, owner checks writing with a resting palm.**
- [ ] **Step 6: Commit** `add ink canvas and palm rejection`.

### Task 5: Tools, colors, undo/redo

**Files:**
- Create: `app/src/main/java/com/notes/lite/tools/ToolState.kt`, `UndoStack.kt`
- Test: `app/src/test/java/com/notes/lite/tools/ToolStateTest.kt`, `UndoStackTest.kt`

**Interfaces:**
- Consumes: `Stroke`.
- Produces:
  - `enum class ToolMode { PEN, ERASER }`
  - `class ToolState { var mode: ToolMode; var colorArgb: Int; var width: Float; val favorites: List<Int> (max 5); fun addFavorite(c: Int); fun nextFavorite() }`
  - `class UndoStack { fun add(s: Stroke); fun undo(): Stroke?; fun redo(): Stroke?; fun current(): List<Stroke> }`.

- [ ] **Step 1: Write failing tests: `undoRemovesLastStroke`, `redoRestoresIt`, `newStrokeClearsRedo`, `favoritesCappedAtFive`, `nextFavoriteWrapsAround`, `undoOnEmptyReturnsNull`.**
- [ ] **Step 2: Run; expected FAIL.**
- [ ] **Step 3: Implement both classes. The eraser removes whole strokes touched by the eraser path (stroke eraser, cheaper than pixel erasing).**
- [ ] **Step 4: Run; expected PASS. Add toolbar UI wiring (color row, thickness slider, eraser/undo/redo buttons) in `MainActivity`.**
- [ ] **Step 5: Commit** `add tools, favorites, undo`.

### Task 6: Pen button mapping

Depends on the Task 2 finding. If the buttons do not reach the app, implement only the settings screen and on-screen toolbar actions, and tell the owner.

**Files:**
- Create: `app/src/main/java/com/notes/lite/pen/ButtonMapper.kt`, `app/src/main/java/com/notes/lite/ui/SettingsActivity.kt`
- Test: `app/src/test/java/com/notes/lite/pen/ButtonMapperTest.kt`

**Interfaces:**
- Consumes: `ToolState`, `UndoStack`.
- Produces:
  - `enum class ButtonAction { ERASER, UNDO, REDO, PEN, NEXT_COLOR }`
  - `class ButtonMapper { var primary: ButtonAction; var secondary: ButtonAction; fun onButtonsChanged(pressedBefore: Int, pressedNow: Int): ButtonAction? }`, firing once per new press, never while held, never on release.
  - Settings are saved in `SharedPreferences`.

- [ ] **Step 1: Write failing tests: `primaryPressFiresPrimaryAction`, `secondaryPressFiresSecondaryAction`, `holdDoesNotRepeat`, `releaseFiresNothing`, `bothPressedFiresBoth`, `remapChangesAction`.**
- [ ] **Step 2: Run; expected FAIL.**
- [ ] **Step 3: Implement `ButtonMapper`; wire `InkView` to call it from `MotionEvent.buttonState`.**
- [ ] **Step 4: Run; expected PASS. Owner tests the real buttons on the Pad.**
- [ ] **Step 5: Commit** `add pen button mapping`.

### Task 7: Notes storage, folders, search, resume, autosave

**Files:**
- Create: `app/src/main/java/com/notes/lite/storage/NoteRepository.kt`, `Autosaver.kt`, `app/src/main/java/com/notes/lite/ui/NoteListActivity.kt`
- Test: `app/src/test/java/com/notes/lite/storage/NoteRepositoryTest.kt`

**Interfaces:**
- Consumes: `Note`, `NoteCodec`.
- Produces: `class NoteRepository(root: File)` with `createNote(folder: String, title: String): NoteId`, `load(id): Note`, `save(id, note)` (writes to a temp file then renames, so a crash never corrupts), `listFolders(): List<String>`, `listNotes(folder): List<NoteId>`, `search(titleQuery: String): List<NoteId>`, `lastOpened(): NoteId?`; `class Autosaver` that saves 3 seconds after the last stroke and on `onPause`.

- [ ] **Step 1: Write failing tests: `saveThenLoad`, `crashDuringSaveKeepsOldFile`, `slashesInTitleAreSafe`, `duplicateTitlesGetDistinctFiles`, `searchIsCaseInsensitive`, `lastOpenedPersists`.**
- [ ] **Step 2: Run; expected FAIL.**
- [ ] **Step 3: Implement the repository and autosaver. `MainActivity` opens `lastOpened()` directly; a "new note" button creates and opens an empty note.**
- [ ] **Step 4: Run; expected PASS.**
- [ ] **Step 5: Commit** `add storage, folders, search, autosave, resume`.

### Task 8: Themes, page styles, pen memory

**Files:**
- Create: `app/src/main/java/com/notes/lite/ui/PageBackground.kt`, `Theme.kt`
- Modify: `ToolState.kt` (per-button brush memory), `NoteCodec.kt` untouched (page style already stored)
- Test: `app/src/test/java/com/notes/lite/ui/PageBackgroundTest.kt`

**Interfaces:**
- Produces: `fun lineYPositions(style: PageStyle, height: Float, spacing: Float): List<Float>` (empty for BLANK); `enum class AppTheme { DARK, PAPER }`; `ToolState` remembers last color and width separately for pen and eraser mode, saved in `SharedPreferences`.

- [ ] **Step 1: Write failing tests: `blankHasNoLines`, `linedSpacedEvenly`, `gridHasBothAxes`.**
- [ ] **Step 2: Run; expected FAIL.**
- [ ] **Step 3: Implement; background lines are drawn once into the offscreen bitmap, not on each redraw.**
- [ ] **Step 4: Run; expected PASS.**
- [ ] **Step 5: Commit** `add themes, page styles, pen memory`.

### Task 9: Release build

**Files:**
- Modify: `.github/workflows/build.yml`

**Interfaces:**
- Produces: a workflow that, on a pushed tag like `v1.0.0`, builds `assembleRelease`, signs it with a keystore stored in repo secrets, and attaches the APK to a GitHub Release.

- [ ] **Step 1: Generate a keystore (owner keeps a backup) and add secrets in repo settings.**
- [ ] **Step 2: Add the release job.**
- [ ] **Step 3: Push tag `v1.0.0`; verify the Release page has an installable APK, and the owner installs it on the Pad.**
- [ ] **Step 4: Commit** `add signed release workflow`.

## Self-review notes

- Every version 1 feature in the design maps to a task: resume, autosave, new note, folders, search (7); pen memory, favorites (5, 8); themes and page styles (8); palm rejection (4); buttons (2, 6); CI/APK (1, 9).
- Names checked across tasks: `ToolState`, `UndoStack`, `ButtonAction`, `NoteRepository`, `NoteCodec`, `PageStyle`.
- Android Studio is not needed: all builds run in CI. Only the owner's tablet tests (Tasks 2, 4, 6, 9) need hands on the device.
