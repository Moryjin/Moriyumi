<div align="center">

<img src="website/assets/icon.png" alt="Moriyumi v5.1.0 Studio Icon" width="120" height="120" />

<h1>Moriyumi — Arabic Second-Brain, Focus Discipline &amp; Tablet Studio (<code>v5.2.0</code>)</h1>

<p><strong>100% Offline Signed Android Vault · Fluid Spring Choreography · Confirmed Safe Note Deletion · Zero Demo Data · Strict Focus Writing Timer · Adaptive Daily Word Goal &amp; Streak · 3-Layer Auto-Save (<code>500ms</code>) · Guided Tour Assistant · Seed-to-Bloom Idea Forest · Flowchart Studio (<code>PNG</code>) · Two-Pane Tablet Studio · Google Drive Backup · <code>0</code> Network Permissions</strong></p>

<p>
  <a href="https://github.com/Moryjin/Moriyumi/releases/latest"><img src="https://img.shields.io/badge/Download_APK-v5.2.0-E8B04A?style=for-the-badge&logo=android&logoColor=0D0F14" alt="Download APK v5.2.0" /></a>
  <a href="https://moryjin.github.io/Moriyumi/"><img src="https://img.shields.io/badge/Live_Website-Interactive_Demo-4FD1B8?style=for-the-badge&logo=githubpages&logoColor=0D0F14" alt="Live Interactive Website" /></a>
  <a href="https://github.com/Moryjin/Moriyumi/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/Moryjin/Moriyumi/ci.yml?branch=main&style=for-the-badge&label=Kotlin%20CI&color=22C55E" alt="CI Status" /></a>
  <img src="https://img.shields.io/badge/Network_Permissions-0_(100%25_Offline)-22C55E?style=for-the-badge" alt="Zero Network Permissions" />
  <img src="https://img.shields.io/badge/Signing-Official_RSA--2048-E8B04A?style=for-the-badge" alt="Official Permanent Release Signing" />
  <img src="https://img.shields.io/badge/Tablet-Two--Pane_Studio-38BDF8?style=for-the-badge" alt="Tablet Two-Pane Studio" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-1E293B?style=for-the-badge" alt="MIT License" /></a>
</p>

<p>
  <a href="README.md"><strong>اقرأ بالعربية</strong></a> ·
  <a href="https://moryjin.github.io/Moriyumi/"><strong>Try Interactive Website Live</strong></a> ·
  <a href="https://github.com/Moryjin/Moriyumi/releases/latest"><strong>Download Official Signed APK / AAB (v5.2.0)</strong></a> ·
  <a href="#idea-contributors"><strong>Idea Contributors</strong></a>
</p>

<br />

<img src="docs/images/moriyumi-v51-showcase.png" alt="Real Moriyumi v5.1.0 Android emulator showcase: Tablet Two-Pane Studio, Vault Goal Strip, and Strict Focus Timer" width="100%" />

</div>

<br />

<p align="center"><img src="docs/images/divider-atelier.svg" alt="" width="100%" /></p>

## Highlights in **`Moriyumi v5.1.0`**

| Pillar | Concrete Capability |
| :--- | :--- |
| **Official Permanent Release Signing (`RSA-2048`)** | Every Release `APK` and Play Store `AAB` from `v5.1.0` onward is signed via CI Secrets with a permanent 25-year certificate (`SHA-256: 19:AB:3E:7D:1B:44:A4:9F:51:D5:6B:A3:C7:C2:6D:D9:0C:B6:03:7E:19:11:34:9E:72:B5:79:0C:CA:01:70:FB`) so in-place upgrades preserve local vaults seamlessly. |
| **Strict Focus Writing Timer & Leave-App Warnings** | Start a writing session and leave the app for `1–5` minutes (configurable) — Moriyumi fires recurring local `AlarmManager` notifications carrying your **own personal motivation message** and live daily progress until you return to writing. Zero network permissions. |
| **Adaptive Daily Word Goal & Writing Streak** | Pick any daily target (`50–20,000` words, default `500`), track live progress right in the Vault header, earn `+120 XP` & daily streak flames, and optionally auto-escalate (`+50/+100/+150/+200` words every `7/14/30` completed days). |
| **3-Layer Bulletproof Auto-Save** | Automatic persistence `500ms` after typing pauses + `15s` continuous-typing safety flush + immediate `ON_PAUSE`/`ON_STOP` flush on app switch or screen-off, backed by a live `✓ محفوظ تلقائياً` status badge. |
| **First-Launch Interactive Guided Tour Assistant** | 5-step RTL onboarding walkthrough introducing the Vault, Idea Forest, and Flowchart Studio while letting new writers configure their initial Daily Word Goal & personal return message on the spot (replayable anytime from Settings). |
| **Seed-to-Bloom Idea Forest (`500–1,000w` Rewards)** | Plant one Seed idea → grows into a Sapling that pauses until branched (`>= 2` child notes) → expands on a 60fps Botanical Canvas → unlocks Silver (`+300 XP`) or Golden Mythic (`+650 XP` + 5 exclusive botanical stickers) rewards with spam-word filtering. |
| **Flowchart Studio (`PNG`) & 3D Knowledge Globe** | Infinite pan/zoom diagram canvas with 5 geometric shapes, labeled directional arrows, `Room v4` persistence, and high-res `PNG` export — alongside the 3D orbital `[[WikiLink]]` knowledge globe. |
| **4-Format Export + Native Google Drive Backup** | Export open notes to Arabic RTL `PDF`, `Word (.docx)`, `.txt`, or `.md`; back up and restore complete vaults (notes + trees + diagrams + stickers) via **Google Drive** (`FileProvider` + `SAF`, optional `AES-256-GCM`) with **zero network permissions**. |
| **Adaptive Two-Pane Tablet Studio & Pure Canvas** | Zero internal title bar inside open notes, floating Top/Outline/Bottom navigator pill, `100,000+` word sectioned editor, `NavigationRail` (`>= 600dp`), and full Master-Detail Split-Screen (`>= 840dp`). |

---

## Idea Contributors &amp; Bug Hunters

Deep appreciation to the contributors whose ideas and bug reports shaped **Moriyumi**:
- **Idea Contributors**: **Rania Talhan (`رانيا طلحان`)** · **Ziad Mofreh (`زياد مفرح`)** · **Rayan Falaki (`ريان فلكي`)**
- **Bug Hunters &amp; QA**: **Mohamed Amine (`محمد أمين`)** · **Moussa Ali (`موسى علي`)**

---

## Build & Verify Locally

Requires `JDK 17` and `Android SDK (API 35)`:

```bash
./gradlew :core:model:test :core:security:test :core:database:testDebugUnitTest :core:data:testDebugUnitTest :app:testDebugUnitTest
./gradlew :app:assembleRelease :app:bundleRelease
```

- **Latest Official Signed Release (`v5.2.0`)**: [GitHub Releases](https://github.com/Moryjin/Moriyumi/releases/latest)
- **Live Interactive Showcase**: [https://moryjin.github.io/Moriyumi/](https://moryjin.github.io/Moriyumi/)
- **License**: [`MIT License`](LICENSE)
