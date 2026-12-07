<div align="center">

<img src="website/assets/icon.png" alt="Moriyumi v2.0.1 Icon" width="112" height="112" />

<h1>Moriyumi — موريومي (<code>v2.0.1</code>)</h1>

<p><strong>استوديو الملاحظات الذكي والخزنة البيومترية — تطبيق أندرويد أصلي بانتقالات شاشة سلسة وواجهة هادئة بلغة Kotlin وJetpack Compose</strong></p>

<p>
  <a href="https://github.com/Moryjin/Moriyumi/releases/latest"><img src="https://img.shields.io/badge/Download_APK-v2.0.1-F2B84B?style=for-the-badge&logo=android&logoColor=0D0E12" alt="Download APK v2.0.1" /></a>
  <a href="https://moryjin.github.io/Moriyumi/"><img src="https://img.shields.io/badge/Website-Live_Atelier-5CD6C0?style=for-the-badge&logo=githubpages&logoColor=0D0E12" alt="Live Website" /></a>
  <a href="https://github.com/Moryjin/Moriyumi/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/Moryjin/Moriyumi/ci.yml?branch=main&style=for-the-badge&label=Kotlin%20CI&color=22C55E" alt="CI Status" /></a>
  <img src="https://img.shields.io/badge/Kotlin-2.1.20-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.1.20" />
  <img src="https://img.shields.io/badge/Vault-Biometric_%2B_Encrypted-15171E?style=for-the-badge" alt="Biometric Vault" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-1E293B?style=for-the-badge" alt="MIT License" /></a>
</p>

<p>
  <a href="https://github.com/Moryjin/Moriyumi/releases/latest"><strong>تحميل الإصدار v2.0.1 (APK / AAB)</strong></a> ·
  <a href="https://moryjin.github.io/Moriyumi/"><strong>الموقع التفاعلي الحي</strong></a> ·
  <a href="README_EN.md"><strong>English README</strong></a> ·
  <a href="#البنية-المعمارية-6-وحدات-kotlin"><strong>المعمارية</strong></a>
</p>

<br />

<img src="docs/images/moriyumi-v2-hero-banner.png" alt="Moriyumi v2.0.0 Ink and Amber Atelier Hero Banner" width="100%" />

</div>

<br />

<p align="center"><img src="docs/images/divider-atelier.svg" alt="" width="100%" /></p>

<div dir="rtl" align="right">

## النقلة الجيلية: من `Expo v1.0.0` إلى `Kotlin Native v2.0.0`

أُعيد بناء **موريومي (`Moriyumi v2.0.0`)** من الصفر بلغة `Kotlin 2.1.20` و`Jetpack Compose Material 3` بهوية **«مرسم الحبر والعنبر — Ink & Amber Atelier»**، مع انتقالات تنقّل سلسة تدعم `RTL`، وواجهة مستخدم خالية من المصطلحات التقنية، مع الاحتفاظ بالنسخة الأرشيفية السابقة على الفرع `archive/expo-v1`.

### لماذا كانت إعادة البناء ضرورية؟ (إصلاح 6 عيوب حرجة من `v1.0.0`)

| المجال | الخلل الحرج في `v1.0.0` (`Expo/OnSpace`) | الحل الهندسي المعتمد في `v2.0.0` (`Kotlin Native`) |
| :--- | :--- | :--- |
| **حفظ البيانات** | `noteService.ts` كان يعتمد على `localStorage` الخاص بالمتصفح — ما يعني ضياع البيانات على أندرويد! | قاعدة بيانات محلية أصلية **`Room SQLite`** (`notes`, `folders`, `tags`, `chat_messages`) مع تدفقات تفاعلية `StateFlow`. |
| **الأمان والخزنة** | تخزين نمط القفل كنص مكشوف (`plaintext`) ومؤقت قفل تلقائي يعيد ضبط نفسه بلا توقف! | تجزئة ملحية **`PBKDF2WithHmacSHA256`** (`120,000` تكرار) + مقارنة زمنية ثابتة + **`BiometricPrompt`** حقيقي + حساب خمول دقيق + نسخ احتياطي مشفّر **`AES-256-GCM`**. |
| **التلعيب والشارات** | خطأ `stale-state` في `GamificationContext.tsx` كان يمسح سلسلة الأيام (`Streak`) عند الحفظ. | تحديثات ذرية عبر **`DataStore`** + كامل الـ **`25` شارة قابلة للجمع** عبر 4 مستويات ندرة (`Common` / `Rare` / `Epic` / `Legendary`). |
| **الذكاء الاصطناعي** | مرتبط بدالة سحابية مغلقة (`OnSpace Edge`) تتعطل تماماً بدون خادم خاص. | دعم متعدد المزودين **`BYOK`** (`Google Gemini`, `OpenAI`, `Groq`, `OpenRouter`) + **محرك كتابة محلي 100% دون إنترنت** (`Improve`, `Summarize`, `Generate Title`, `Extract Points`, `Checklist`, `Translate`, `Offline Chat`). |
| **الخصوصية والنظافة** | ملف `.env` مرفوع في المستودع مع أكثر من `130` حزمة غير مستخدمة وإعلانات محتملة. | حذف كامل للملفات الحساسة، **صفر إعلانات وصفر تتبع**، وفحص أمني إلزامي داخل `GitHub Actions CI`. |
| **الهوية والأداء** | واجهة عامة ثقيلة بتشغيل `JS Bridge` وخطوط معتمدة على الشبكة. | واجهة **`Ink & Amber Atelier`** أصلية (`60fps+`) بـ 3 ثيمات (`Dark Atelier`, `Paper Light`, `Pure AMOLED`) وخطوط عربية مدمجة محلياً (`IBM Plex Sans Arabic` + `Readex Pro`). |

</div>

<p align="center"><img src="docs/images/divider-atelier.svg" alt="" width="100%" /></p>

<div align="center">

## معرض واجهات مرسم الحبر والعنبر (`v2.0.0`)

<img src="docs/images/moriyumi-v2-screens-showcase.png" alt="Moriyumi v2.0.0 Four-Pillar Interface Showcase" width="100%" />

</div>

<p align="center"><img src="docs/images/divider-atelier.svg" alt="" width="100%" /></p>

<div dir="rtl" align="right">

## أبرز المزايا في `Moriyumi v2.0.0`

- **استوديو الملاحظات الفوري (`Notes Atelier`)**: بطاقات `Bento` بتثبيت (`Pin`)، مفضلة، فلاتر فورية، ألوان مميزة للملاحظات، مجلدات ووسوم، وسلة محذوفات قابلة للاستعادة.
- **محرر ذكي مع تسجيل صوتي ونطق آلي (`Rich Editor + Voice + TTS`)**: تنسيق سريع (`H1`, قوائم مهام `[ ]`, اقتباسات)، تسجيل مذكرات صوتية `M4A (AAC)` محلية مع تشغيل فوري، وقراءة صوتية `Text-to-Speech` للملاحظات.
- **مساعد ذكاء اصطناعي مرن (`Offline + BYOK Multi-Provider`)**: يعمل فور التثبيت بدون أي مفتاح عبر محرك معالجة ذكي محلي، ويمكن ربطه بمفتاحك الشخصي من `Gemini` أو `OpenAI` أو `Groq` أو `OpenRouter` (يُخزّن محلياً على جهازك فقط).
- **خزنة الأمان البيومترية والنسخ المشفّر (`Biometric & AES-256-GCM Vault`)**: قفل برمز `PIN` مشفر (`PBKDF2-SHA256`)، فتح بالبصمة/الوجه (`FragmentActivity` + `BiometricPrompt`)، مؤقت قفل تلقائي حقيقي، وتصدير/استعادة نسخة احتياطية مشفّرة `AES-256-GCM`.
- **نظام التلعيب والإنجازات (`Gamification & 25 Stickers`)**: مستويات خبرة `XP`، سلسلة التزام يومية ذرية بدون أخطاء، و`25` شارة مقسمة إلى 4 فئات ندرة مع إشعار فتح فوري داخل التطبيق.

</div>

<p align="center"><img src="docs/images/divider-atelier.svg" alt="" width="100%" /></p>

<div dir="rtl" align="right">

## البنية المعمارية (`6` وحدات `Kotlin`)

</div>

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

## الإصدارات والتحميل

- **النسخة النهائية `v2.0.0`**: حمّل ملف `moriyumi-v2.0.0-kotlin.apk` أو حزمة `moriyumi-v2.0.0-play.aab` مباشرة من [صفحة الإصدارات](https://github.com/Moryjin/Moriyumi/releases/latest) مع بصمات التحقق `SHA-256`.
- **النسخة المؤرشفة `v1.0.0`**: متاحة للقراءة المرجعية على فرع [`archive/expo-v1`](https://github.com/Moryjin/Moriyumi/tree/archive/expo-v1).
- **الرخصة**: مرخّص بموجب رخصة [`MIT License`](LICENSE).

</div>
