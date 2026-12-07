<div align="center">

<img src="website/assets/icon.png" alt="Moriyumi v4.0.0 Obsidian Vault Icon" width="124" height="124" />

<h1>Moriyumi — The Generational Leap (<code>v4.0.0</code>)</h1>

<p><strong>Arabic-First Second-Brain Vault: Pure No-Title Writing Canvas · Black Ops II-Inspired 3D Rotating Knowledge Globe · 100,000+ Word Book Engine · 100 Collectible Stickers · Native Offline <code>MD · Word (.docx) · PDF</code></strong></p>

<p>
  <a href="https://github.com/Moryjin/Moriyumi/releases/latest"><img src="https://img.shields.io/badge/Download_APK-v4.0.0-A882FF?style=for-the-badge&logo=android&logoColor=121218" alt="Download APK v4.0.0" /></a>
  <a href="https://moryjin.github.io/Moriyumi/"><img src="https://img.shields.io/badge/Live_3D_Globe-Interactive_Site-5CD6C0?style=for-the-badge&logo=githubpages&logoColor=0D0E12" alt="Live Interactive Website" /></a>
  <a href="https://github.com/Moryjin/Moriyumi/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/Moryjin/Moriyumi/ci.yml?branch=main&style=for-the-badge&label=Kotlin%20CI&color=22C55E" alt="CI Status" /></a>
  <img src="https://img.shields.io/badge/Network_Permissions-0_(100%25_Offline)-22C55E?style=for-the-badge" alt="Zero Network Permissions" />
  <img src="https://img.shields.io/badge/Stickers-100_Across_5_Tiers-F2B84B?style=for-the-badge" alt="100 Stickers" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-1E293B?style=for-the-badge" alt="MIT License" /></a>
</p>

<p>
  <a href="README.md"><strong>اقرأ بالعربية</strong></a> ·
  <a href="https://moryjin.github.io/Moriyumi/"><strong>Try the 3D Knowledge Globe Live</strong></a> ·
  <a href="https://github.com/Moryjin/Moriyumi/releases/latest"><strong>Download APK / AAB (v4.0.0)</strong></a> ·
  <a href="#idea-contributors"><strong>Idea Contributors</strong></a>
</p>

<br />

<img src="docs/images/moriyumi-v4-hero-banner.png" alt="Moriyumi v4.0.0 Hero Banner" width="100%" />

</div>

<br />

<p align="center"><img src="docs/images/divider-atelier.svg" alt="" width="100%" /></p>

## What Ships in **`Moriyumi v4.0.0`**

| Pillar | Concrete Capability |
| :--- | :--- |
| **3D Rotating Knowledge Globe** | Inspired by the iconic planetary map-select rotation in *Black Ops II*: drag to spin a holographic 3D sphere of your notes connected by curved great-circle orbital arcs, tap any node or waypoint chip to smoothly fly-rotate and lock onto it with tactical radar rings, or flip instantly to 2D Force-Directed Spring Physics. |
| **Pure No-Title Open Note Canvas** | Opening a note drops you straight into clean prose with zero title header cluttering the page in either Edit or Reading Mode. Vault labels auto-derive from the first line, with an optional quiet Rename dialog tucked inside Properties. |
| **100,000+ Word Massive-Text Engine** | Unbounded adaptive editor + Smart Chapter/Sectioned editing mode + virtualized `LazyColumn` Reading View with real Scroll-to-Heading outline jumps + off-main-thread debounced indexing + In-Note Find & Replace + 50-step Undo/Redo + Room v3 `NoteSummary` projections. |
| **Native Offline `MD · Word (.docx) · PDF`** | Import & export `.md` (with YAML Frontmatter & full Obsidian-ready `.zip` vault export), pure-Kotlin streaming OpenXML `.docx` import/export with native Arabic RTL (`<w:bidi/>` & `<w:rtl/>`), and offline `PDF` text extraction + built-in `PdfRenderer` viewer + RTL multi-page `PDF` export. |
| **100 Collectible Stickers & Vault Emblem** | 100 unique stickers across 5 rarity tiers (`35 Common`, `28 Rare`, `20 Epic`, `12 Legendary`, `5 Mythic`), filterable album, milestone unlocks, and the ability to pin any unlocked sticker as your custom Vault Emblem. |
| **Verifiable Zero-Internet Privacy** | Zero AI, zero `OkHttp`, and **zero `INTERNET` or `ACCESS_NETWORK_STATE` permissions** in `AndroidManifest.xml`, backed by `PBKDF2-SHA256` PIN/Biometric lock and `AES-256-GCM` encrypted backups. |

<p align="center"><img src="docs/images/divider-atelier.svg" alt="" width="100%" /></p>

## Idea Contributors

Special thanks and appreciation to everyone who helped shape Moriyumi's vision and user experience:
- **Rania Talhan (رانيا طلحان)** — Idea & Experience Contributor.

<p align="center"><img src="docs/images/divider-atelier.svg" alt="" width="100%" /></p>

## Local Build & Verification

Requires **JDK 17** and **Android SDK (API 35)**:

```bash
./gradlew :core:model:test :core:security:test :core:database:testDebugUnitTest :core:data:testDebugUnitTest :app:testDebugUnitTest
./gradlew :app:assembleRelease :app:bundleRelease
```

## Releases & License

- **Latest Release (`v4.0.0`)**: Download `moriyumi-v4.0.0-kotlin.apk` or `moriyumi-v4.0.0-play.aab` with verified `SHA-256` checksums on the [Releases Page](https://github.com/Moryjin/Moriyumi/releases/latest).
- **License**: Released under the [MIT License](LICENSE).
