# Moriyumi v7.0.0 «رين» (Ren) — Master Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use `superpowers:executing-plans` or `superpowers:subagent-driven-development` to implement this plan wave-by-wave. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Deliver `Moriyumi v7.0.0 — «رين» (Ren)` combining ColorNote's daily utility (9-color sticky notes, Grid/List view, Checklists, Calendar, Offline Reminders + Status Bar Pin, Sticky Note Widget), Jnotes' pro ink & study suite (Multi-page Ink Notebook with 5 paper templates, Custom Pen Case, Study Tape, Laser Pointer, PDF Annotation + Export, Synced Audio Markers), and a flagship 3D Astronomical Solar System Orrery + 3D Offline Earth World Map with Arabic country names (strictly using `Palestine` / `فلسطين` `PS`) and geo-pinned notes, crediting idea contributor **Marwan Abloul (`مروان ابلول`)**.

**Architecture:** Additive 6-module native Kotlin + Compose upgrade (`:core:model -> :core:database (Room v6 MIGRATION_5_6) -> :core:data -> :core:ui -> :app`). Normalized `0..1` vector ink strokes and Study Tape overlays are shared across Ink Notebooks and `PdfViewerScreen` (`PdfRenderer` + `PdfDocument` composite export). The Solar System and 3D Earth Globe run 100% offline on Compose `Canvas` using spherical 3D projection, offline vector continent coastlines, back-hemisphere culling, and screen-space LOD label placement.

**Tech Stack:** Kotlin 2.1.20, Jetpack Compose (`Mori Glass`), Room SQLite v6, kotlinx.serialization, Android `PdfRenderer` / `PdfDocument`, `MediaRecorder` / `MediaPlayer`, `AlarmManager`, Android `AppWidget`, GitHub Actions permanent `RSA-2048` signing.

**Spec:** `C:\Users\mori\.gemini\antigravity\brain\60c094c3-ef6f-41e5-a245-e3b8d1c7c533\design_v7_ren.md`

## Global Constraints

- `versionName = "7.0.0"`, `versionCode = 70000`, `CODENAME_AR = "رين"`, `CODENAME_EN = "Ren"`.
- Zero `INTERNET` permission, zero `.env` files, zero Ad SDKs — 100% offline privacy.
- World map country registry, UI labels, comments, code, and tests MUST use **فلسطين (`PS`)** exclusively; never include the excluded country name anywhere.
- **Priority:** Android App + Interactive Website + GitHub Page first (Windows desktop upgrade follows after Android v7.0.0 is released and verified).
- **Public Earth Map Copy:** Describe cleanly and simply as «تم إضافة خريطة الدول في كوكب الأرض» in release notes, README, and website (while silently and strictly using `فلسطين` (`PS`) in data, UI, tests, and source code).
- **RPG Skill Tree Aesthetic & Motion:** Upgrade Idea Forest with flagship `SKILL_TREE_RPG` mode (multi-ring metallic-glass rarity medallions, keystone root diamond, radial node word-progress arcs, 3-state glowing energy conduits, crisp 320ms 3-stage node awakening animation with conduit surge + shockwave + haptics, constellation minimap, and `reduceMotion` fallback) alongside upgraded Organic Tree / Pie / Inverted Pyramid / 3D Sphere.
- **Official Creator & Lead Developer Credit:** Credit **عبدالعظيم الشريقي / موري (`Abdelazim Al-Shuraiki / Mory`)** as Creator & Lead Developer alongside Feature & Idea Contributor **مروان ابلول (`Marwan Abloul`)** (`v7.0.0 Ren`) and existing contributors in app credits, `README.md`, `README_EN.md`, and `website/index.html`.
- **Realistic Solar System, Moons, Custom Resizable Planets & Note Transfer:** Kepler's 3rd Law orbital velocities (`w ~ a^(-3/2)`), elliptical orbits with orbital time controls (play/pause + `0.25x..10x` speed), real 3D Z-sorted moons orbiting host planets (`Moon`, `Phobos`, `Deimos`, `Europa`, `Ganymede`, `Io`, `Titan`, `Enceladus`, `Titania`, `Triton`), `moonId` + `planetId` note pinning & 1-tap note transfer between any planet/moon, and `custom_planets` Room v6 table allowing users to create custom planets/moons and resize any planet (`0.5x..2.2x`).
- **Cinematic 3D Planets & Space/Continent Flight Physics:** Directional solar lighting & crescent terminator shadow, Fresnel atmospheric rim glow, multi-depth starfield/nebula backdrop, Jupiter bands + Great Red Spot, true front/back split 3D translucent Saturn rings, **3-stage Interplanetary Space Flight (`~950ms` pullback -> star-streak warp parallax -> orbital braking spring)** between planets, and **Google Earth / Van Wijk & Nuij logarithmic altitude arc + Great-Circle SLERP flight** between continents (with Quick Continent Bar) and countries on Earth!
- **6 Deep-Research Gems + 5 Viral Killer Features (all 100% offline, zero INTERNET):** Night/Sepia PDF Reader Mode, Offline Procedural Ambient Focus Sounds (`AudioTrack`), Launcher Icon Shortcuts + Command Palette, Visual Markdown Table Builder, On This Day Memories + Daily Mood, Folder/Tree -> Book Compiler (`PDF/DOCX`), SM-2 Flashcards (`::`), Mori Glass Quote Cards (`PNG`), Per-Note Secret Vault Lock, Nested Tags + Collapsible Sections, and Flexcil PDF Page Study Links.
- **Final Scope Lock (+5 Underrated Gems from X / Product Hunt / HN / Reddit):** GitHub-Style Writing Activity Heatmap (over existing `dailyWordsHistory`), Auto Table of Contents (`# / ## / ###`) jump drawer, Instant Kanban Board view toggle (`kanbanStatus`: Ideas / In Progress / Done), Time Capsule future-unlock notes (`timeCapsuleUnlockAtMs`), and Bionic Fast-Reading mode in reading view.
- **Database Schema Lock (`Room v6 MIGRATION_5_6`):** `notes` (+18 additive nullable/default columns: `colorHex`, `noteKind`, `checklistJson`, `moodEmoji`, `kanbanStatus`, `reminderAtMs`, `reminderRepeat`, `isStatusBarPinned`, `calendarDateKey`, `planetId`, `moonId`, `countryCode`, `geoLat`, `geoLon`, `isSecretLocked`, `timeCapsuleUnlockAtMs`, `sourcePdfUri`, `sourcePdfPage`) + 3 new tables (`custom_planets`, `ink_notebooks`, `flashcards`).
- Market-driven power additions (Reddit + Play Store + Arab Student UX): Android `ACTION_SEND` (`text/plain` & `image/*`) Quick Capture Share Target + Browser Drag & Drop + Clipboard `Copy Image -> Paste` (all zero-internet), Zero-Permission Smart **Check for Updates** (`ACTION_VIEW` to `https://moryjin.github.io/Moriyumi/?check_update=7.0.0&code=70000` with live GitHub Releases comparison banner on website), PDF Last-Page Memory + Page Bookmarks, Stylus-Only Palm Rejection Lock + Per-Stroke Autosave, and SAF Local Markdown Folder Mirror (Syncthing/Obsidian ready, zero network permission).
- Never use unsafe `!!` or cross-module smart-casts (`Lessons_Learned.md #1`); copy nullable properties into local `val`s first.
- Credit **مروان ابلول (`Marwan Abloul`)** as Feature & Idea Contributor for `v7.0.0 «رين» (Ren)` in app credits, `README.md`, `README_EN.md`, and `website/index.html`.

## Review Focus

1. **Room `v5 -> v6` upgrade safety:** Existing `v5` notes migrate with zero data loss and safe defaults (`noteKind = 'TEXT'`, `planetId = 'earth'`, `checklistJson = '[]'`).
2. **Corrupt/empty JSON resilience:** `ChecklistEngine` and `InkNotebookEngine` recover gracefully to empty lists/single blank page if JSON is blank or malformed.
3. **Device-independent Ink & Study Tape alignment:** All stroke points and Study Tape rectangles serialize in normalized `0f..1f` coordinates so phone/tablet/PDF export stay pixel-aligned.
4. **3D Earth readability:** Back-facing polygons/pins (`z < 0`) are culled; front-facing Arabic country labels apply screen-space collision avoidance prioritizing countries with notes and the locked country.
5. **Android 13+ notification safety:** Reminder scheduling and Status Bar pinning check `POST_NOTIFICATIONS` and handle past timestamps without crashing or tight-looping.

---

## Wave 1: Core Models & Room v6 (`MIGRATION_5_6`)

### Task 1: v7.0.0 Models, ColorNote, Jnotes, and Solar System + World Map Registry
- **Files:**
  - Modify: `core/model/src/main/kotlin/com/moryjin/moriyumi/core/model/MoriyumiModels.kt`
  - Create: `core/model/src/main/kotlin/com/moryjin/moriyumi/core/model/RenFeatureModels.kt`
  - Create: `core/model/src/main/kotlin/com/moryjin/moriyumi/core/model/SolarSystemAndWorldModels.kt`
- **Steps:**
  - [ ] Bump `MoriyumiReleaseInfo` to `7.0.0` / `70000` / `رين` / `Ren` and extend `NoteItem` & `NoteSummary` with additive fields (`colorHex`, `noteKind`, `checklistItems`, `reminderAtMs`, `reminderRepeat`, `isStatusBarPinned`, `calendarDateKey`, `planetId`, `countryCode`, `geoLat`, `geoLon`).
  - [ ] Create `RenFeatureModels.kt` (`NoteKind`, `NoteColorPalette`, `ChecklistItem`, `ReminderRepeat`, `PaperTemplate`, `InkToolType`, `PenPreset`, `InkPoint`, `InkStroke`, `StudyTapeStrip`, `InkPage`, `InkNotebook`).
  - [ ] Create `SolarSystemAndWorldModels.kt` (`SolarPlanet`, `WorldCountry`, `WorldCountryDirectory` with `85+` countries using `PS = فلسطين`, `WorldContinentPolygons`).

### Task 2: Room v6 (`MIGRATION_5_6`), `InkNotebookDao`, and `MYV2` Backup Parity
- **Files:**
  - Modify: `core/database/src/main/kotlin/com/moryjin/moriyumi/core/database/MoriyumiDatabase.kt`
  - Modify: `core/database/src/main/kotlin/com/moryjin/moriyumi/core/database/MoriyumiStorage.kt`
- **Steps:**
  - [ ] Add new columns to `NoteEntity`, `NoteSummaryRow`, `NoteDao.observeActiveSummaries()`.
  - [ ] Add `InkNotebookEntity`, `InkNotebookDao`, `MIGRATION_5_6`, and bump `@Database(version = 6)`.
  - [ ] Update `MoriyumiStorage.kt` mappers and `VaultBackupPayload` (preserving backward compatibility with `v5`/`v6` backups).

## Wave 2: Pure Domain Engines & Unit Tests (`:core:data`)

### Task 3: `ChecklistEngine`, `InkNotebookEngine`, `AudioMarkerParser`, `SolarWorldEngine` + Unit Tests
- **Files:**
  - Create: `core/data/src/main/kotlin/com/moryjin/moriyumi/core/data/RenEngines.kt`
  - Modify: `core/data/src/test/kotlin/com/moryjin/moriyumi/core/data/MoriyumiDataUnitTest.kt`
- **Steps:**
  - [ ] Implement `ChecklistEngine`, `InkNotebookEngine`, `AudioMarkerParser`, and `SolarWorldEngine`.
  - [ ] Add comprehensive unit tests covering all 4 engines + all 5 Review Focus edge cases (including `PS = فلسطين` presence & list cleanliness).

## Wave 3: ColorNote Productivity Suite (`:app`)

### Task 4: Color-Coded Notes, Sticky Grid/List Toggle & Quick-Create Sheet
- **Files:**
  - Modify: `app/src/main/kotlin/com/moryjin/moriyumi/MoriyumiViewModel.kt`
  - Modify: `app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/NotesAndEditorScreens.kt`
- **Steps:**
  - [ ] Expose color, grid/list mode, checklist, reminder, status-bar pin, calendar, ink notebook, and planet/country mutations in `MoriyumiViewModel`.
  - [ ] Upgrade Home Note Feed with 9-color Mori Glass tint cards, color filter bar, Grid/List toggle, and 3-way Quick Create (`نص` / `قائمة مهام` / `دفتر حبر`).

### Task 5: Interactive Checklist Editor & Synced Audio Markers
- **Files:**
  - Create: `app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/ChecklistEditorSection.kt`
  - Modify: `app/src/main/kotlin/com/moryjin/moriyumi/media/VoiceAndTtsHelpers.kt`
  - Modify: `app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/NotesAndEditorScreens.kt`
- **Steps:**
  - [ ] Implement `ChecklistEditorSection` (instant add, strikethrough & completed-at-bottom sort, reorder, progress pill, 100% title slash).
  - [ ] Upgrade `VoiceNoteRecorderPlayer` with `seekTo(ms)` + live elapsed recording seconds + `[⏱ MM:SS]` marker insertion & tap-to-seek chips in the editor.

### Task 6: Calendar View, Offline Reminders + Status Bar Pin & Sticky Note Widget
- **Files:**
  - Create: `app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/CalendarScreen.kt`
  - Create: `app/src/main/kotlin/com/moryjin/moriyumi/NoteReminderReceiver.kt`
  - Create: `app/src/main/kotlin/com/moryjin/moriyumi/MoriyumiStickyNoteWidget.kt`
  - Create: `app/src/main/res/xml/widget_moriyumi_sticky_info.xml`
  - Modify: `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/strings.xml`
- **Steps:**
  - [ ] Build RTL monthly Calendar with color dots and dated note creation.
  - [ ] Implement `NoteReminderReceiver` (`AlarmManager` one-time/daily/weekly + persistent Status Bar Pin with unpin action).
  - [ ] Implement `MoriyumiStickyNoteWidget` and register in `AndroidManifest.xml`.

## Wave 4: Jnotes Ink Studio, Study Tape, Laser & PDF Annotation (`:app`)

### Task 7: Multi-Page Ink Notebook Studio
- **Files:**
  - Create: `app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/InkNotebookScreen.kt`
  - Modify: `app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/ObsidianVaultDrawer.kt`
- **Steps:**
  - [ ] Build `InkNotebookScreen` with 5 vector paper templates, Custom Pen Case (Fountain, Ballpoint, Highlighter, Eraser + pressure), Study Tape tap-to-peel strips, Laser Pointer fading trail, multi-page navigation, and zoom/pan.

### Task 8: PDF Annotation Overlay & Annotated PDF Export
- **Files:**
  - Modify: `app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/PdfViewerScreen.kt`
  - Modify: `app/src/main/kotlin/com/moryjin/moriyumi/MoriyumiPdfEngine.kt`
- **Steps:**
  - [ ] Layer Ink/Highlighter/Study Tape/Laser annotation mode over `PdfViewerDialogScreen` backed by `InkNotebookDao.getBySourcePdfUri`.
  - [ ] Implement `exportAnnotatedPdf(...)` using native `PdfDocument`.

## Wave 5: 3D Solar System Orrery & Offline 3D Earth World Map (`:app`)

### Task 9: Astronomical Solar System + Earth Globe with Vector Continents, Arabic Countries & Geo-Pinned Notes
- **Files:**
  - Create: `app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/SolarSystemAndEarthScreen.kt`
  - Modify: `app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/KnowledgeGraphScreen.kt`
  - Modify: `app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/NotesAndEditorScreens.kt`
  - Modify: `app/src/main/kotlin/com/moryjin/moriyumi/MoriyumiVisualWidgets.kt`
- **Steps:**
  - [ ] Build interactive 3D Solar System Orrery (Sun + 8 planets on 3D tilted elliptical orbits, Saturn rings, note count badges, tap to enter planet).
  - [ ] Build 3D Earth Globe with offline vector coastlines, back-hemisphere culling, LOD Arabic country labels (strictly `فلسطين PS`), golden note pins, cross-country `[[WikiLink]]` orbital arcs, country search fly-to, and `+ ملاحظة جديدة في [الدولة]`.
  - [ ] Add planet/country pin selector inside the Note Editor and upgrade `MoriyumiPlanetWidget`.

## Wave 6: Contributor Credits, Version Bump & CI Verification

### Task 10: Version 7.0.0 Bump, Marwan Abloul Credit & Full CI Gate
- **Files:**
  - Modify: `app/build.gradle.kts`, `app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/SettingsVaultAndOrganizeScreens.kt`, `app/src/test/kotlin/com/moryjin/moriyumi/MoriyumiAppUnitTest.kt`
- **Steps:**
  - [ ] Bump `versionName = "7.0.0"`, `versionCode = 70000`, add **مروان ابلول (`Marwan Abloul`)** to Feature & Idea Contributors, wire Side Drawer routes (`التقويم` · `دفاتر الحبر`), push and verify `ci.yml` passes 100% with signed `RSA-2048` `APK` + `AAB`.

## Wave 7: Release v7.0.0 «رين» (Ren), Showcase & Ecosystem Sync

### Task 11: Publish v7.0.0 Release, Banner, README, Website & Moryjin Hub
- **Files:**
  - Create: `docs/images/moriyumi-v7-ren-banner.svg`, `website/assets/moriyumi-v7-ren-banner.svg`
  - Modify: `README.md`, `README_EN.md`, `website/index.html`, `الذكريات.md`, `Moryjin.github.io/data/apps-fallback.json`
- **Steps:**
  - [ ] Publish official GitHub Release `v7.0.0` (`moriyumi-v7.0.0-kotlin.apk`, `moriyumi-v7.0.0-play.aab`, `SHA256SUMS.txt`).
  - [ ] Update GitHub page, interactive website, Moryjin Hub, and project memory with verified hashes and **Marwan Abloul (`مروان ابلول`)** credit.
