<div align="center">

<img src="website/assets/icon.png" alt="Moriyumi v2.0.0 Icon" width="112" height="112" />

<h1>Moriyumi — Ink &amp; Amber Atelier</h1>

<p><strong>Offline-First Smart Notes Studio, Multi-Provider AI &amp; Biometric Vault — Ground-Up Native Kotlin + Jetpack Compose Rebuild</strong></p>

<p>
  <a href="https://moryjin.github.io/Moriyumi/"><img src="https://img.shields.io/badge/Live_Atelier-GitHub_Pages-F2B84B?style=for-the-badge&logo=githubpages&logoColor=0D0E12" alt="Live Website" /></a>
  <a href="https://github.com/Moryjin/Moriyumi/releases/latest"><img src="https://img.shields.io/badge/Release-v2.0.0-5CD6C0?style=for-the-badge&logo=android&logoColor=0D0E12" alt="Release v2.0.0" /></a>
  <a href="https://github.com/Moryjin/Moriyumi/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/Moryjin/Moriyumi/ci.yml?branch=main&style=for-the-badge&label=Kotlin%20CI&color=22C55E" alt="CI Status" /></a>
  <img src="https://img.shields.io/badge/Kotlin-2.1.20-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.1.20" />
  <img src="https://img.shields.io/badge/Jetpack_Compose-Material_3-F2B84B?style=for-the-badge&logo=jetpackcompose&logoColor=0D0E12" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Security-PBKDF2_%2B_AES--256--GCM-15171E?style=for-the-badge" alt="Security" />
</p>

<p>
  <a href="README.md"><strong>اقرأ بالعربية</strong></a> ·
  <a href="https://moryjin.github.io/Moriyumi/"><strong>Interactive Live Site</strong></a> ·
  <a href="https://github.com/Moryjin/Moriyumi/releases/latest"><strong>Download APK / AAB</strong></a> ·
  <a href="#6-module-kotlin-architecture"><strong>Architecture</strong></a>
</p>

<br />

<img src="docs/images/moriyumi-v2-hero-banner.png" alt="Moriyumi v2.0.0 Hero Banner" width="100%" />

</div>

<br />

<p align="center"><img src="docs/images/divider-atelier.svg" alt="" width="100%" /></p>

## Generational Leap: From `Expo v1.0.0` to `Kotlin Native v2.0.0`

**Moriyumi v2.0.0** is a ground-up native Android rebuild engineered in **Kotlin 2.1.20** and **Jetpack Compose Material 3**, introducing the **Ink & Amber Atelier** design system while preserving the legacy `v1.0.0` snapshot intact on [`archive/expo-v1`](https://github.com/Moryjin/Moriyumi/tree/archive/expo-v1).

### Six Critical `v1.0.0` Defects Eliminated

| Pillar | Critical Defect in `v1.0.0` (`Expo/OnSpace`) | Engineering Fix in `v2.0.0` (`Kotlin Native`) |
| :--- | :--- | :--- |
| **Persistence** | `noteService.ts` relied on browser-only `localStorage` — notes failed to persist reliably on Android. | Native **`Room SQLite`** database (`notes`, `folders`, `tags`, `chat_messages`) exposed via reactive `StateFlow`. |
| **Vault Security** | Plaintext lock pattern storage and a broken auto-resetting `setInterval` lock timer. | Salted **`PBKDF2WithHmacSHA256`** (`120,000` iterations), constant-time PIN comparison, real **`BiometricPrompt`** (`FragmentActivity`), real inactivity `shouldAutoLock(...)`, and **`AES-256-GCM`** encrypted JSON backups. |
| **Gamification** | Stale-state bug in `GamificationContext.tsx` overwrote daily streaks on write. | Atomic **`DataStore`** state updates preserving all **25 collectible stickers** across 4 rarity tiers (`Common`, `Rare`, `Epic`, `Legendary`). |
| **AI Studio** | Locked to a single closed OnSpace edge function. | Multi-provider **BYOK** (`Google Gemini`, `OpenAI`, `Groq`, `OpenRouter`) plus a **100% offline smart writing engine** (`Improve`, `Summarize`, `Generate Title`, `Extract Points`, `Checklist`, `Translate`, `Offline Chat`). |
| **Privacy & Hygiene** | Committed `.env` file and 130+ bloated unused packages. | Scrubbed `.env`, **zero ads & zero telemetry**, enforced by an automated CI hygiene gate. |
| **Visual Craft** | Generic bridge-rendered UI with network-dependent fonts. | Native **Ink & Amber Atelier** in 3 calibrated themes (`Dark Atelier`, `Paper Light`, `Pure AMOLED`) with bundled Arabic/Latin typography (`IBM Plex Sans Arabic` + `Readex Pro`). |

<p align="center"><img src="docs/images/divider-atelier.svg" alt="" width="100%" /></p>

<div align="center">

## Four-Pillar Interface Showcase

<img src="docs/images/moriyumi-v2-screens-showcase.png" alt="Moriyumi v2.0.0 Interface Showcase" width="100%" />

</div>

<p align="center"><img src="docs/images/divider-atelier.svg" alt="" width="100%" /></p>

## 6-Module Kotlin Architecture

```mermaid
flowchart TD
    APP[":app<br/>Jetpack Compose Screens, Navigation,<br/>FragmentActivity BiometricPrompt, Voice & TTS"]
    UI[":core:ui<br/>Ink & Amber Atelier Theme (Dark / Paper / AMOLED),<br/>Bundled Arabic Fonts & Reusable Components"]
    DATA[":core:data<br/>GamificationEngine (25 Stickers),<br/>Multi-Provider & Offline AiEngine, AES-256 BackupEngine"]
    DB[":core:database<br/>Room SQLite (Notes, Folders, Tags, Chat)<br/>+ Atomic DataStore Preferences"]
    SEC[":core:security<br/>PBKDF2WithHmacSHA256 (120k),<br/>Constant-Time Verify, AES-256-GCM, Inactivity Guard"]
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

<p align="center"><img src="docs/images/divider-atelier.svg" alt="" width="100%" /></p>

## Local Build & Verification

Requires **JDK 17** and **Android SDK (API 35)**:

```bash
# Run unit tests across all modules
./gradlew :core:model:test :core:security:test :core:database:testDebugUnitTest :core:data:testDebugUnitTest :app:testDebugUnitTest

# Build Release APK and Google Play AAB
./gradlew :app:assembleRelease :app:bundleRelease
```

## Releases & License

- **Latest Release (`v2.0.0`)**: Download `moriyumi-v2.0.0-kotlin.apk` or `moriyumi-v2.0.0-play.aab` with verified `SHA-256` checksums on the [Releases Page](https://github.com/Moryjin/Moriyumi/releases/latest).
- **Legacy Snapshot (`v1.0.0`)**: Preserved read-only on [`archive/expo-v1`](https://github.com/Moryjin/Moriyumi/tree/archive/expo-v1).
- **License**: Released under the [MIT License](LICENSE).
