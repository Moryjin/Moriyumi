<div align="center">

<img src="docs/images/vaelith-github-hero.svg" alt="VÆLITH — Beyond the Ordinary" width="100%" />

<br />
<br />

<p>
  <a href="https://moryjin.github.io/Moriyumi/"><img src="https://img.shields.io/badge/Website-V%C3%86LITH_Showcase-A78BFA?style=for-the-badge&labelColor=101019" alt="Official Website" /></a>
  <a href="https://github.com/Moryjin/Moriyumi/releases/latest"><img src="https://img.shields.io/badge/Releases-Android_%26_Windows-E8E2D8?style=for-the-badge&labelColor=171B31" alt="GitHub Releases" /></a>
  <a href="https://github.com/Moryjin/Moriyumi/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/Moryjin/Moriyumi/ci.yml?branch=main&style=for-the-badge&label=CI&labelColor=101019&color=5AD9A8" alt="CI Status" /></a>
  <a href="SECURITY.md"><img src="https://img.shields.io/badge/Network-Zero_INTERNET_Permission-5AD9A8?style=for-the-badge&labelColor=101019" alt="Zero Internet Permission" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-D9D7E2?style=for-the-badge&labelColor=171B31" alt="MIT License" /></a>
</p>

<p>
  <a href="README.md"><strong>اقرأ بالعربية</strong></a> &nbsp;|&nbsp;
  <a href="https://moryjin.github.io/Moriyumi/"><strong>Official Website</strong></a> &nbsp;|&nbsp;
  <a href="https://github.com/Moryjin/Moriyumi/releases"><strong>Releases</strong></a> &nbsp;|&nbsp;
  <a href="https://moryjin.github.io/Moriyumi/privacy.html"><strong>Privacy Policy</strong></a> &nbsp;|&nbsp;
  <a href="SECURITY.md"><strong>Security &amp; Verification</strong></a> &nbsp;|&nbsp;
  <a href="CHANGELOG.md"><strong>Changelog</strong></a>
</p>

</div>

<p align="center"><img src="docs/images/vaelith-divider.svg" alt="" width="100%" /></p>

## About **`VÆLITH` (`فاليث` · `1.0.0 "Ren"`)**

**VÆLITH — Beyond the Ordinary.** An offline-first knowledge studio, handwriting notebook, and encrypted personal vault for **Android** and **Windows** with **zero `INTERNET` permission**, zero analytics, zero ads, and first-class Arabic RTL craftsmanship.

> **Seamless Upgrade Compatibility:** `VÆLITH 1.0.0 "Ren"` (`versionCode = 80000`) is the official evolution of **`Moriyumi`** (`v1–v7`). It preserves the Android package ID (`com.moryjin.moriyumi`), Room database migration history, and signing identity so existing users upgrade in place without losing a single note.

---

## Four Pillars of `VÆLITH 1.0 "Ren"`

| Pillar | Capabilities |
| :--- | :--- |
| **Writing Studio & Organization** | Decoupled sectioned editor built for 200,000-character manuscripts, Markdown & tables, `[[WikiLinks]]`, checklists, sticky grid & Kanban board, RTL Calendar with 12-week activity heatmap, local reminders, and home-screen widgets. |
| **Ink Notebooks, PDF & Study** | Multi-page Ink Notebooks with 5 vector paper templates and palm rejection, built-in PDF viewer with live annotation & annotated PDF export, `SM-2` spaced-repetition flashcards, `PNG` quote cards, synced local voice notes, and procedural ambient focus audio. |
| **Idea Forest & 3D Solar System** | Living multi-style idea & skill trees growing from your writing, interactive Knowledge Graph, and a 3D Solar System with Kepler's 3rd Law orbital dynamics, customizable planets & moons, and continent-mapped Earth. |
| **Verifiable Offline Security** | Zero `INTERNET` permission (enforced by a CI merged-manifest gate), `AES-256-GCM` secret-note encryption backed by `AndroidKeyStore + PIN`, monotonic lockout & widget/notification redaction, `MYV3` AAD-bound backups (`600,000` PBKDF2), and hardened Windows `WPF/WebView2` (`DPAPI` + origin-locked host bridge). |

---

## Measured Performance (`10,000` Notes · `R8` Benchmark Build on Real Phone)

Every metric below was measured on a real Android phone against a seeded 10,000-note vault (reproduction commands in [`docs/perf/STAGE5_RESULTS.md`](docs/perf/STAGE5_RESULTS.md)):

| Scenario (`10,000` notes) | Baseline | After Stage 5 |
| :--- | :---: | :---: |
| **Cold Startup (median)** | `309 ms` | **`203 ms`** (`min 168 ms`) |
| **Notes List (16-fling `85 ms` stress)** | `9.50%` jank · `P90 = 57 ms` | **`0.27%` jank · `P90 = 14 ms` · `Slow UI = 0`** |
| **200,000-char Manuscript Editor** | `4.17%` jank · `P90 = 18 ms` | **`1.30–1.84%` · `P50 = 8 ms` · `P90 = 10 ms`** |
| **Memory Footprint (`dumpsys meminfo`)** | — | **`TOTAL PSS = 139 MB` · `JavaHeap = 20.8 MB`** |

---

## Security & Verification

Every security property is backed by a runnable command rather than marketing claims:
- **Security Policy & Verification Commands:** [`SECURITY.md`](SECURITY.md)
- **Threat Model (In-Scope & Explicitly Out-of-Scope):** [`docs/security/THREAT_MODEL.md`](docs/security/THREAT_MODEL.md)
- **Hardening Plan & Whole-Vault Encryption Memo:** [`docs/security/PROTECTION_PLAN.md`](docs/security/PROTECTION_PLAN.md)
- **Official Privacy Policy:** [https://moryjin.github.io/Moriyumi/privacy.html](https://moryjin.github.io/Moriyumi/privacy.html)

---

## Build & Verify Locally

Requires **`JDK 17`**, **`Android SDK (API 36)`**, and (for Windows Desktop) **`.NET 8 SDK`**:

```powershell
# Android unit tests (all 5 modules including Stage 3P security & hostile fixtures)
.\gradlew.bat :core:model:test :core:security:test :core:database:testDebugUnitTest :core:data:testDebugUnitTest :app:testDebugUnitTest

# Full Stage 3P security verification suite (tests + Lint + aapt2 manifest diff + exported allowlist + secret scan)
powershell -ExecutionPolicy Bypass -File .\scripts\security\run_security_suite.ps1

# Windows Desktop (.NET 8) xUnit tests
dotnet test desktop-windows\MoriyumiDesktop.sln -c Release
```

---

## Creator & Contributors

- **Creator & Lead Developer:** **Abdelazim Al-Shuraiki / Mory (`عبدالعظيم الشريقي / موري`)**
- **Feature & Idea Contributors:** **Marwan Abloul (`مروان ابلول`)** · **`morax21hp`** · **Rania Talhan (`رانيا طلحان`)** · **Ziad Mofreh (`زياد مفرح`)** · **Rayan Falaki (`ريان فلكي`)**
- **Bug Hunters & QA:** **Mohamed Amine (`محمد أمين`)** · **Moussa Ali (`موسى علي`)**

See [`CONTRIBUTING.md`](CONTRIBUTING.md) to get involved. Licensed under [`MIT License`](LICENSE).
