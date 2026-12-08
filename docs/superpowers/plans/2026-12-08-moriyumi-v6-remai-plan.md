# Moriyumi v6.0.0 «ريماي» (Remai) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Deliver `Moriyumi v6.0.0 «ريماي» (Remai)` (`versionCode = 60000`) with Mori Glass (Liquid Glass) UI, Minimalist 3-tab Home + rich Side Drawer, first-class Folders, true Ghost Placeholders, rebuilt multi-tree Idea Forest (fixed Bézier trunk, 4 visual shapes, node placement, node images), calm milestone-based Achievements + Hub, Tree & Planet Home Screen Widgets, and `morax21hp` feature contributor credit.

**Architecture:** Multi-module Clean Architecture (`:core:model` → `:core:database` → `:core:data` → `:core:ui` → `:app`). Non-destructive Room migration `v4 → v5` (`MIGRATION_4_5`) adds per-tree visual style, custom node slot/coordinates, and node image URI to `notes`. Pure-Kotlin engines in `:core:data` remain 100% JVM unit-testable. Home Screen Widgets render crisp offscreen `android.graphics.Canvas` bitmaps inside `AppWidgetProvider`s with Mori Glass frames.

**Tech Stack:** Kotlin 2.1, Jetpack Compose, Material 3, Room SQLite v5, Preferences DataStore, Kotlinx Serialization, Android AppWidgetProvider + Canvas Bitmaps, JUnit 4 + Coroutines Test.

**Spec:** `docs/superpowers/specs/2026-12-08-moriyumi-v6-remai-design.md`

## Global Constraints

- `applicationId = "com.moryjin.moriyumi"`, `versionCode = 60000`, `versionName = "6.0.0"`, `codenameAr = "ريماي"`, `codenameEn = "Remai"`.
- `minSdk = 24`, `compileSdk = 35`, `targetSdk = 35`, `Java 17`.
- `100%` offline, `0% AI`, zero ads/trackers, zero `.env` files.
- Full Arabic RTL support (`ibm_plex_sans_arabic` + `readex_pro`), zero smart-cast across Gradle modules (`val x = state` before null checks per `Lessons_Learned.md`).
- Backward compatibility with existing `v2.x–v5.x` backups and Room v4 databases (`MIGRATION_4_5` must preserve all existing notes, folders, tags, snapshots, and diagrams).

## Review Focus

- Existing v4 Room DB upgrades cleanly to v5 without losing notes, folders, or trees (`MIGRATION_4_5` default values).
- New seeds, branches, and daily notes start with `content = ""` so ghost placeholders vanish on first keystroke without manual deletion.
- Deleting a folder never deletes its notes (unassigns `folderId = null` safely so notes stay visible in `الكل`).
- Rapid writing bursts (100+ words/min) NEVER trigger repeated achievement popups; milestones unlock deterministically and silently when `quietAchievements = true`.
- Missing/revoked node image URIs on Tree canvas or Home Widgets fail gracefully to vector glyphs without crashing.

---

### Task 1: Release Registry, Models v6, Room `MIGRATION_4_5`, & Engines (TDD)

**Files:**
- Modify: `core/model/src/main/kotlin/com/moryjin/moriyumi/core/model/MoriyumiModels.kt`
- Modify: `core/model/src/main/kotlin/com/moryjin/moriyumi/core/model/IdeaTreeAndDiagramModels.kt`
- Modify: `core/database/src/main/kotlin/com/moryjin/moriyumi/core/database/MoriyumiDatabase.kt`
- Modify: `core/database/src/main/kotlin/com/moryjin/moriyumi/core/database/MoriyumiStorage.kt`
- Modify: `core/data/src/main/kotlin/com/moryjin/moriyumi/core/data/IdeaTreeAndDiagramEngines.kt`
- Modify: `core/data/src/main/kotlin/com/moryjin/moriyumi/core/data/MoriyumiEngines.kt`
- Modify: `core/data/src/test/kotlin/com/moryjin/moriyumi/core/data/MoriyumiDataUnitTest.kt`
- Modify: `app/build.gradle.kts` (`versionCode = 60000`, `versionName = "6.0.0"`)

**Deliverables:**
- `MoriyumiReleaseInfo` (`v6.0.0`, `ريماي`, `Remai`).
- `MoriyumiThemeMode.MORI_GLASS`.
- `IdeaTreeVisualStyle` (`ORGANIC_TREE`, `PIE_SUNBURST`, `INVERTED_PYRAMID`, `SPHERE_3D`).
- `NoteItem` / `NoteEntity` / `IdeaTreeBranchNode` / `IdeaTreeStatus` extended with `treeVisualStyle`, `treeNodeSlot`, `treeNodePosX`, `treeNodePosY`, `treeNodeImageUri`.
- `MoriyumiSettings` extended with `quietAchievements: Boolean = true`, `unseenAchievementsCount: Int = 0` (in `GamificationState`).
- `MoriyumiGamificationEngine`: deterministic spaced milestones (`100, 500, 1000, 2500, 5000, 10000, 25000, 50000, 100000` words) replacing 40-word spam.
- `IdeaTreeGrowthEngine`: propagates `visualStyle`, `slotIndex`, `posX`, `posY`, `imageUri` cleanly for unlimited trees.
- Unit tests passing for milestone pacing, multi-tree evaluation with styles/slots/images, and zero-spam behavior.

---

### Task 2: Mori Glass (`Liquid Glass`) Theme & `:core:ui` Primitives

**Files:**
- Modify: `core/ui/src/main/kotlin/com/moryjin/moriyumi/core/ui/theme/MoriyumiTheme.kt`
- Create: `core/ui/src/main/kotlin/com/moryjin/moriyumi/core/ui/components/MoriGlassComponents.kt`
- Modify: `core/ui/src/main/kotlin/com/moryjin/moriyumi/core/ui/components/MoriyumiComponents.kt`

**Deliverables:**
- `MoriGlassDark` palette (deep refractive indigo-slate backdrop, luminous frosted surfaces, ice-cyan/amber highlights).
- `MoriGlassSurface`, `MoriGlassCard`, `MoriGlassPill`, `MoriGlassActionChip`, `MoriGlassBackdrop` with specular top-left rim gradients, layered depth, and optional API 31+ blur accent.
- Minimal 3-tab `PHONE_PRIMARY_TABS = listOf(NOTES, FOREST, GRAPH)` with upgraded Liquid Glass `AtelierFloatingBottomBar`.

---

### Task 3: Minimal Home Screen, First-Class Folders, Ghost Placeholders, & Mori Glass Drawer

**Files:**
- Modify: `app/src/main/kotlin/com/moryjin/moriyumi/MoriyumiViewModel.kt`
- Modify: `app/src/main/kotlin/com/moryjin/moriyumi/MainActivity.kt`
- Modify: `app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/NotesAndEditorScreens.kt`
- Modify: `app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/ObsidianVaultDrawer.kt`

**Deliverables:**
- Zero pre-filled placeholder prose in `plantSeedIdea`, `growBranchNote`, and `openOrCreateDailyNote`; true ghost hints in all 3 editor modes (`BasicTextField`, sectioned `BasicTextField`, massive `EditText`) + parent-branch glass chip in editor header.
- Minimalist `NotesStudioScreen`: calm 3-element top bar + Mori Glass Folder Rail (`الكل` + folders + `+ مجلد`) + breathable note cards with 1-tap "نقل إلى مجلد" + Liquid Glass `+` FAB.
- Folder rename/delete safely unassigning `folderId = null` on affected notes (`FolderDao.clearFolderFromNotes`).
- Upgraded `ObsidianVaultDrawer`: houses all power tools, expandable Folders section, Diagrams, Templates, Import, Focus Timer, Achievements Hub (with subtle unseen glow dot), Trash, Settings, and `v6.0.0 «ريماي»` badge.
- Quiet achievements respected in `MainActivity` (no intrusive banners when `quietAchievements = true`).

---

### Task 4: Rebuilt Idea Forest Studio v6 (Fixed Tree + 4 Shapes + Node Placement + Images + Unlimited Trees)

**Files:**
- Create: `app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/IdeaTreeVisualRenderers.kt`
- Modify: `app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/IdeaForestScreen.kt`

**Deliverables:**
- Prominent **Your Forest (`غابتك`)** multi-tree visual switcher + always-visible `+ شجرة جديدة` & `تحويل ملاحظة لشجرة` (unlimited trees).
- Per-tree live **4-Shape Selector**: `🌳 شجرة عضوية` (`ORGANIC_TREE`), `🥧 فطيرة` (`PIE_SUNBURST`), `🔻 هرم مقلوب` (`INVERTED_PYRAMID`), `🌐 كرة 3D` (`SPHERE_3D`).
- Tall `420dp` interactive canvas + Fullscreen toggle + Pinch-to-Zoom & Pan + exact Cubic Bézier branch joining (zero detached branches!) + unlimited depth rendering.
- **Node Placement**: attach new OR existing vault note to any parent node + choose position (`تلقائي` / `يسار` / `يمين` / `قمة`) or toggle **Drag-to-Place** directly on the canvas to persist `(posX, posY)`.
- **Node Images**: pick/remove image per tree node via `OpenDocument("image/*")` with downsampled cached `ImageBitmap` medallion rendering on all 4 visual shapes.

---

### Task 5: Calm Achievements Hub + `morax21hp` Feature Contributor Credit + Settings

**Files:**
- Modify: `app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/ChatAndGamificationScreens.kt`
- Modify: `app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/SettingsVaultAndOrganizeScreens.kt`

**Deliverables:**
- `GamificationScreen` ("صالة الإنجازات") marks unseen achievements seen on visit, displays clear milestone progression cards + unlocked stickers + pinned emblem.
- `SettingsScreen` adds `Mori Glass` theme card, `الوضع الهادئ للإنجازات` toggle, `v6.0.0 «ريماي» (Remai)` official release badge, and **`morax21hp`** under **«المساهمون في الميزات والأفكار»**.

---

### Task 6: Android Home Screen Widgets (`Tree Widget`, `Planet Widget`, & `Mori Glass Quick Widget`)

**Files:**
- Create: `app/src/main/kotlin/com/moryjin/moriyumi/MoriyumiVisualWidgets.kt`
- Modify: `app/src/main/kotlin/com/moryjin/moriyumi/MoriyumiQuickNoteWidget.kt`
- Create: `app/src/main/res/drawable/bg_mori_glass_widget.xml`
- Create: `app/src/main/res/layout/widget_moriyumi_tree.xml`
- Create: `app/src/main/res/layout/widget_moriyumi_planet.xml`
- Create: `app/src/main/res/xml/widget_moriyumi_tree_info.xml`
- Create: `app/src/main/res/xml/widget_moriyumi_planet_info.xml`
- Modify: `app/src/main/res/layout/widget_moriyumi_quick_note.xml`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/src/main/kotlin/com/moryjin/moriyumi/MainActivity.kt` (deep-link widget actions to `FOREST` / `GRAPH` tabs!)

**Deliverables:**
- Crisp offscreen `Bitmap` Canvas renderers for `MoriyumiTreeWidget` (draws active tree in its chosen visual style!) and `MoriyumiPlanetWidget` (draws glowing 3D Knowledge Planet with live node count & orbital arcs!).
- Mori Glass styling on `MoriyumiQuickNoteWidget`.
- Automatic widget refresh whenever notes/trees/gamification update.

---

### Task 7: Verification, Unit Tests, Gradle Release/Debug Build, & Memory Update

**Files:**
- Modify: `app/src/test/kotlin/com/moryjin/moriyumi/MoriyumiAppUnitTest.kt`
- Modify: `README.md`, `الذكريات.md`

**Verification:**
- Run `.\gradlew.bat testDebugUnitTest assembleDebug` in `C:\Users\mori\.gemini\antigravity\scratch\Moriyumi` and confirm **0 errors, 100% tests passing, APK built cleanly**.
