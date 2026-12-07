<div align="center">

<img src="website/assets/icon.png" alt="Moriyumi v3.0.0 Icon" width="112" height="112" />

<h1>Moriyumi — موريومي (<code>v3.0.0</code>)</h1>

<p><strong>العقل الثاني وخزنة المعرفة العربية المستوحاة من Obsidian — رسوم متحركة فيزيائية فائقة السلاسة وخصوصية نقية 100% بلا إنترنت وبلا ذكاء اصطناعي</strong></p>

<p>
  <a href="https://github.com/Moryjin/Moriyumi/releases/latest"><img src="https://img.shields.io/badge/Download_APK-v3.0.0-A882FF?style=for-the-badge&logo=android&logoColor=121218" alt="Download APK v3.0.0" /></a>
  <a href="https://moryjin.github.io/Moriyumi/"><img src="https://img.shields.io/badge/Website-Live_Vault-5CD6C0?style=for-the-badge&logo=githubpages&logoColor=0D0E12" alt="Live Website" /></a>
  <a href="https://github.com/Moryjin/Moriyumi/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/Moryjin/Moriyumi/ci.yml?branch=main&style=for-the-badge&label=Kotlin%20CI&color=22C55E" alt="CI Status" /></a>
  <img src="https://img.shields.io/badge/Zero_Internet-100%25_Offline-22C55E?style=for-the-badge" alt="100% Offline" />
  <img src="https://img.shields.io/badge/Kotlin-2.1.20-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.1.20" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-1E293B?style=for-the-badge" alt="MIT License" /></a>
</p>

<p>
  <a href="https://github.com/Moryjin/Moriyumi/releases/latest"><strong>تحميل الإصدار v3.0.0 (APK / AAB)</strong></a> ·
  <a href="https://moryjin.github.io/Moriyumi/"><strong>الموقع التفاعلي الحي</strong></a> ·
  <a href="README_EN.md"><strong>English README</strong></a> ·
  <a href="#المساهمون-في-الأفكار"><strong>المساهمون في الأفكار</strong></a>
</p>

<br />

<img src="docs/images/moriyumi-v2-hero-banner.png" alt="Moriyumi v3.0.0 Obsidian Vault and Motion Edition" width="100%" />

</div>

<br />

<p align="center"><img src="docs/images/divider-atelier.svg" alt="" width="100%" /></p>

<div dir="rtl" align="right">

## النقلة الكبرى في `Moriyumi v3.0.0` — نسخة `Obsidian Vault` والرسوم المتحركة الفائقة

يجمع **موريومي (`Moriyumi v3.0.0`)** روح **العقل الثاني (`Second Brain`)** المستوحاة من **`Obsidian`** مع واجهة عربية أصيلة (`RTL-First`) ونظام **كوريغرافيا حركية فيزيائية (`60/120fps`)** مبني بالكامل بلغة `Kotlin 2.1.20` و`Jetpack Compose`، مع **إزالة الذكاء الاصطناعي وإذن الإنترنت بالكامل** لتبقى خزنتك خاصة `100%` على جهازك وحده.

### أبرز ركائز `v3.0.0`

- **خزنة محلية نقية `100%` بلا إنترنت ولا ذكاء اصطناعي:** أُزيلت أذونات `INTERNET` و`ACCESS_NETWORK_STATE` ومكتبة `OkHttp` بالكامل؛ لا اتصالات خارجية، لا تتبّع، ولا إعلانات — مع ترقية آمنة لقاعدة البيانات (`MIGRATION_1_2`) تحفظ جميع ملاحظات المستخدمين السابقين.
- **نظام الرسوم المتحركة والكوريغرافيا الحركية (`MoriyumiChoreography`):**
  - تمدّد بطاقة الملاحظة بسلاسة إلى المحرّر وعودتها لمكانها (`SharedTransitionLayout` + `sharedBounds`).
  - مستكشف خزنة جانبي بتأثير عمق (`Parallax Drawer`: انحسار المساحة الرئيسية واستدارة الحواف مع السحب).
  - **شبكة معرفة بفيزياء نوابض حيّة (`Force-Directed Spring Physics`)**: امسك واسحب أي عقدة لتتجاوب العقد المتصلة بها بمرونة حقيقية مع نبضات ضوئية على الروابط النشطة.
  - مؤشر شريط سفلي منزلق سائل، عدادات أرقام دوّارة (`Rolling Odometer`)، سحب بطاقات الملاحظات للتثبيت أو السلة مع اهتزاز لمسي، انتقال لوني حي بين المظاهر الـ `4`، وخيار **«وضع الحركة الهادئة»**.
- **واجهة `Obsidian` الكاملة بالعربية:**
  - مستكشف خزنة جانبي بشجرة مجلدات قابلة للطي ووسوم `#وسم` تلقائية.
  - **شريط التبويبات المفتوحة (`Open Document Tabs`)** للتنقل بين حتى `6` ملاحظات بلمسة واحدة.
  - محرر نظيف بلا إطارات مع **شريط الخصائص القابل للطي** و**شريط تنسيق سريع فوق لوحة المفاتيح** و**وضع التركيز (`Zen Mode`)**.
  - `4` مظاهر معايرة: **حبر الليل والعنبر** · **بنفسجي أوبسيديان (`Obsidian Violet`)** · **ورق الاستوديو** · **ليل حالك (`AMOLED`)**.
- **محرك العقل الثاني المتكامل (`MoriyumiKnowledgeEngine`):**
  - روابط معرفية `[[WikiLinks]]` وأسماء مستعارة `[[الملاحظة|الاسم]]` مع **إكمال تلقائي حي** فور كتابة `[[` وإنشاء تلقائي للملاحظات المفقودة.
  - **الروابط الخلفية (`Backlinks`)** + **الإشارات غير المربوطة (`Unlinked Mentions`)** مع زر **«ربط تلقائي»** بضغطة واحدة.
  - **رسم معرفة عالمي + رسم موضعي (`Local Graph`)** داخل كل ملاحظة.
  - **وضع القراءة المنسّقة** مع صناديق `Obsidian Callouts` (`> [!tip]`, `> [!note]`, `> [!important]`, `> [!warning]`, `> [!quote]`) وقوائم مهام تفاعلية وكتل كود.
  - **فهرس العناوين الجانبي (`Outline`)**، **الملاحظات اليومية + خريطة الالتزام (`12` أسبوعاً)**، **`6` قوالب ديناميكية** (`{{date}}`, `{{time}}`, `{{day}}`)، **الانتقال السريع ولوحة الأوامر (`/يومية`, `/رسم`, `/قالب`)**، و**سجل النسخ المحلية للملاحظة (`Snapshots`)**.
- **الأمان والصوت والتصدير:** قفل بالرمز السري والبصمة (`PBKDF2-SHA256` + `BiometricPrompt`)، نسخ احتياطي مشفّر (`AES-256-GCM`)، مذكرات صوتية وتلاوة، وتصدير `PDF` و`Markdown`.

</div>

<p align="center"><img src="docs/images/divider-atelier.svg" alt="" width="100%" /></p>

<div dir="rtl" align="right">

## المساهمون في الأفكار

شكر خاص وتقدير لكل من ساهم في إلهام وتطوير تجربة **موريومي**:
- **رانيا طلحان** — المساهمة في الأفكار وتطوير الرؤية والتجربة.

---

## البنية المعمارية (`6` وحدات `Kotlin` بلا إنترنت)

</div>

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

<p align="center"><img src="docs/images/divider-atelier.svg" alt="" width="100%" /></p>

<div dir="rtl" align="right">

## البناء والاختبار محلياً

يتطلب المشروع `JDK 17` و`Android SDK (API 35)`:

</div>

```bash
# 1. تشغيل جميع اختبارات الوحدات عبر كل الوحدات
./gradlew :core:model:test :core:security:test :core:database:testDebugUnitTest :core:data:testDebugUnitTest :app:testDebugUnitTest

# 2. بناء حزمة Android APK و Play Store AAB (Release)
./gradlew :app:assembleRelease :app:bundleRelease
```

<div dir="rtl" align="right">

## الإصدارات والترخيص

- **أحدث إصدار (`v3.0.0`)**: حمّل `moriyumi-v3.0.0-kotlin.apk` أو `moriyumi-v3.0.0-play.aab` مباشرة من [صفحة الإصدارات](https://github.com/Moryjin/Moriyumi/releases/latest) مع بصمات التحقق `SHA-256`.
- **الرخصة**: مرخّص بموجب [`MIT License`](LICENSE).

</div>
