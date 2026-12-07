<div align="center">

<img src="website/assets/icon.png" alt="Moriyumi v3.0.0 Icon" width="112" height="112" />

<h1>Moriyumi — Obsidian Vault &amp; Motion Edition (<code>v3.0.0</code>)</h1>

<p><strong>Arabic-First Second-Brain Vault Inspired by Obsidian — 60/120fps Physics Animations, Live Knowledge Graph &amp; 100% Zero-Internet Privacy (Zero AI)</strong></p>

<p>
  <a href="https://github.com/Moryjin/Moriyumi/releases/latest"><img src="https://img.shields.io/badge/Download_APK-v3.0.0-A882FF?style=for-the-badge&logo=android&logoColor=121218" alt="Download APK v3.0.0" /></a>
  <a href="https://moryjin.github.io/Moriyumi/"><img src="https://img.shields.io/badge/Website-Live_Vault-5CD6C0?style=for-the-badge&logo=githubpages&logoColor=0D0E12" alt="Live Website" /></a>
  <a href="https://github.com/Moryjin/Moriyumi/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/Moryjin/Moriyumi/ci.yml?branch=main&style=for-the-badge&label=Kotlin%20CI&color=22C55E" alt="CI Status" /></a>
  <img src="https://img.shields.io/badge/Zero_Internet-100%25_Offline-22C55E?style=for-the-badge" alt="Zero Internet" />
  <img src="https://img.shields.io/badge/Kotlin-2.1.20-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.1.20" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-1E293B?style=for-the-badge" alt="MIT License" /></a>
</p>

<p>
  <a href="README.md"><strong>اقرأ بالعربية</strong></a> ·
  <a href="https://moryjin.github.io/Moriyumi/"><strong>Interactive Live Site</strong></a> ·
  <a href="https://github.com/Moryjin/Moriyumi/releases/latest"><strong>Download APK / AAB (v3.0.0)</strong></a> ·
  <a href="#idea-contributors"><strong>Idea Contributors</strong></a>
</p>

<br />

<img src="docs/images/moriyumi-v2-hero-banner.png" alt="Moriyumi v3.0.0 Hero Banner" width="100%" />

</div>

<br />

<p align="center"><img src="docs/images/divider-atelier.svg" alt="" width="100%" /></p>

## What's New in `Moriyumi v3.0.0`

**Moriyumi v3.0.0** transforms Moriyumi into a pure, local-first **Obsidian-inspired Second Brain** engineered in **Kotlin 2.1.20** and **Jetpack Compose**, with **all AI & network dependencies completely removed** (zero `INTERNET` permission in `AndroidManifest.xml`) and a flagship **60/120fps physics motion choreography system**.

- **100% Pure Offline Privacy (Zero AI, Zero Internet Permission):** Removed `INTERNET`, `ACCESS_NETWORK_STATE`, and `OkHttp`. Seamless `Room MIGRATION_1_2` preserves all existing user notes, folders, and tags while adding local note version snapshots (`note_snapshots`).
- **Flagship Compose Motion Choreography (`MoriyumiChoreography`):**
  - `SharedTransitionLayout` + `sharedBounds` hero card-to-editor morphing.
  - Parallax Obsidian Vault Drawer (`scale` + `cornerRadius` coupled live to slide progress).
  - **Live Force-Directed Physics Knowledge Graph** (`GraphPhysicsSolver`): grab & drag nodes to watch connected notes stretch and spring organically with luminous edge signal pulses and pinch-to-zoom.
  - Liquid spring-animated sliding bottom bar pill, vertical rolling digit odometers, tactile swipe-to-pin / swipe-to-trash note cards with haptics, animated theme cross-fade across 4 calibrated themes, and a **Reduce Motion** accessibility toggle.
- **Complete Obsidian-Inspired Workspace (`RTL-First`):**
  - Collapsible Folder Tree + Inline `#tag` Explorer inside the Vault Drawer.
  - **Open Document Tabs Strip**, **Minimalist Borderless Editor**, **Properties Bar**, **Mobile Formatting Ribbon**, **Document Outline**, **Focus / Zen Mode**, and **4 Calibrated Themes** (`Ink & Amber`, `Obsidian Violet`, `Paper Light`, `AMOLED`).
- **Second-Brain Engine (`MoriyumiKnowledgeEngine`):**
  - `[[WikiLinks]]`, `[[Note|Display Alias]]`, live `[[` autocomplete popup, and auto-create missing notes.
  - **Linked Backlinks** + **Unlinked Mentions** with 1-tap auto-linking.
  - **Global & Local Knowledge Graph**, **Live Reading View** with **Obsidian Callouts** (`> [!tip]`, `> [!note]`, `> [!important]`, `> [!warning]`, `> [!quote]`), interactive checklists, **Daily Notes + 12-Week Heatmap**, **6 Dynamic Templates** (`{{date}}`, `{{time}}`, `{{day}}`), **Quick Switcher & Command Palette**, and **Local Note Version Snapshots**.

<p align="center"><img src="docs/images/divider-atelier.svg" alt="" width="100%" /></p>

## Idea Contributors

Special thanks and appreciation to everyone who helped shape Moriyumi's vision and user experience:
- **Rania Talhan (رانيا طلحان)** — Idea & Experience Contributor.

<p align="center"><img src="docs/images/divider-atelier.svg" alt="" width="100%" /></p>

## 6-Module Zero-Network Kotlin Architecture

```mermaid
flowchart TD
    APP[":app<br/>SharedTransitionLayout, Parallax Obsidian Drawer,<br/>Live Physics Graph, Minimalist Editor, Daily Heatmap"]
    UI[":core:ui<br/>MoriyumiChoreography Springs, Animated 4 Themes<br/>(Ink & Amber / Obsidian Violet / Paper / AMOLED)"]
    DATA[":core:data<br/>MoriyumiKnowledgeEngine, GraphPhysicsSolver,<br/>GamificationEngine & Encrypted BackupEngine"]
    DB[":core:database<br/>Room SQLite v2 (MIGRATION_1_2: notes, folders, tags, note_snapshots)<br/>+ Atomic DataStore Preferences"]
    SEC[":core:security<br/>PBKDF2WithHmacSHA256 (120k), BiometricPrompt,<br/>AES-256-GCM Encrypted Backups"]
    MODEL[":core:model<br/>Pure Kotlin Domain Models & Sticker Catalog"]

    APP --> UI
    APP --> DATA
    APP --> DB
    APP --> SEC
    APP --> MODEL
    UI --> MODEL
    DATA --> DB
    DATA --> SEC
    DATA --> MODEL
    DB --> MODEL
    SEC --> MODEL
```

## Local Build & Verification

Requires **JDK 17** and **Android SDK (API 35)**:

```bash
./gradlew :core:model:test :core:security:test :core:database:testDebugUnitTest :core:data:testDebugUnitTest :app:testDebugUnitTest
./gradlew :app:assembleRelease :app:bundleRelease
```

## Releases & License

- **Latest Release (`v3.0.0`)**: Download `moriyumi-v3.0.0-kotlin.apk` or `moriyumi-v3.0.0-play.aab` with verified `SHA-256` checksums on the [Releases Page](https://github.com/Moryjin/Moriyumi/releases/latest).
- **License**: Released under the [MIT License](LICENSE).
