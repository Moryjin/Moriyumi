<div align="center">

<img src="docs/images/vaelith-github-hero.svg" alt="VÆLITH — فاليث · Beyond the Ordinary" width="100%" />

<br />
<br />

<p>
  <a href="https://moryjin.github.io/Vaelith/"><img src="https://img.shields.io/badge/Website-V%C3%86LITH_Showcase-A78BFA?style=for-the-badge&labelColor=101019" alt="Official Website" /></a>
  <a href="https://github.com/Moryjin/Vaelith/releases/latest"><img src="https://img.shields.io/badge/Releases-Android_%26_Windows-E8E2D8?style=for-the-badge&labelColor=171B31" alt="GitHub Releases" /></a>
  <a href="https://github.com/Moryjin/Vaelith/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/Moryjin/Vaelith/ci.yml?branch=main&style=for-the-badge&label=CI&labelColor=101019&color=5AD9A8" alt="CI Status" /></a>
  <a href="SECURITY.md"><img src="https://img.shields.io/badge/Network-Zero_INTERNET_Permission-5AD9A8?style=for-the-badge&labelColor=101019" alt="Zero Internet Permission" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-D9D7E2?style=for-the-badge&labelColor=171B31" alt="MIT License" /></a>
</p>

<p>
  <a href="https://moryjin.github.io/Vaelith/"><strong>الموقع الرسمي</strong></a> &nbsp;|&nbsp;
  <a href="https://github.com/Moryjin/Vaelith/releases"><strong>التحميل والإصدارات</strong></a> &nbsp;|&nbsp;
  <a href="https://moryjin.github.io/Vaelith/privacy.html"><strong>سياسة الخصوصية</strong></a> &nbsp;|&nbsp;
  <a href="SECURITY.md"><strong>الأمان والتحقق</strong></a> &nbsp;|&nbsp;
  <a href="CHANGELOG.md"><strong>سجل التغييرات</strong></a> &nbsp;|&nbsp;
  <a href="README_EN.md"><strong>English README</strong></a>
</p>

</div>

<p align="center"><img src="docs/images/vaelith-divider.svg" alt="" width="100%" /></p>

<div dir="rtl" align="right">

## عن **`VÆLITH` (`فاليث` · `1.0.0 «رين»`)**

**فاليث (`VÆLITH` — ما وراء المألوف)** استوديو معرفة وملاحظات ودفاتر حبر وخزنة مشفّرة يعمل محلياً بالكامل على **أندرويد** و**ويندوز** دون إذن `INTERNET`، ودون إعلانات أو تتبّع أو خوادم خارجية.

> **توافق الترقية الكامل:** `VÆLITH 1.0.0 «رين»` (`versionCode = 80001`) هو التطور الرسمي لتطبيق **`Moriyumi`** السابق (`v1–v7`)، ويحافظ على معرّف الحزمة وقاعدة البيانات وتوقيع الشهادة لتمكين التثبيت المباشر فوق الإصدارات السابقة دون فقدان أي ملاحظة.

---

## الركائز الأربع في `VÆLITH 1.0 «رين»`

| الركيزة | القدرات الفعلية في التطبيق |
| :--- | :--- |
| **المرسم، المحرر، والتنظيم** | محرر سلس للملاحظات اليومية والمخطوطات الطويلة (`200,000` حرف بتقسيم أقسام)، دعم `Markdown` والجداول وروابط الويكي `[[...]]`، قوائم المهام، العرض الشبكي ولوحة كانبان، التقويم العربي مع خريطة النشاط وذكريات «في مثل هذا اليوم»، التذكيرات المحلية، وويدجت الشاشة الرئيسية. |
| **دفتر الحبر، `PDF`، والدراسة** | دفاتر كتابة يدوية بـ `5` قوالب ورق متجهية مع قفل راحة اليد، قارئ `PDF` مع الكتابة والتظليل وتصدير `PDF` معلّق، بطاقات التكرار المتباعد (`SM-2`)، بطاقات اقتباس `PNG`، تسجيل صوتي محلي مع علامات وقت متزامنة، وأصوات تركيز محيطية مولّدة محلياً. |
| **غابة الأفكار والنظام الشمسي `3D`** | أشجار أفكار ومهارات حية تنمو بكتابتك، رسم بياني تفاعلي للمعرفة، ونظام شمسي ثلاثي الأبعاد بحركة مدارية وفق قانون كبلر الثالث، أقمار وكواكب قابلة للتخصيص وتغيير الحجم، وكوكب الأرض بالقارات. |
| **الخصوصية والأمان القابلان للتحقق** | صفر إذن `INTERNET` (مفروض ببوابة `CI` على المانيفست المدمج)، دعم كامل لـ `12` لغة عالمية مع تبديل فوري و`RTL/LTR` ديناميكي، تشفير فعلي للملاحظات السرية (`AES-256-GCM` بجذر `AndroidKeyStore + PIN`)، قفل تطبيق مع تأخير متصاعد رتيب وتعتيم للويدجت والإشعارات، نسخ احتياطية مشفّرة `MYV3` (`600,000` دورة `PBKDF2` + ربط `AAD`) مع نسخ واستعادة مباشرة عبر `Google Drive` و`SAF`، وتحصين ويندوز بـ `DPAPI` وجسر `WebView2` مقيّد الأصل. |

---

## الأداء المقاس على هاتف حقيقي (`10,000` ملاحظة · حزمة `R8`)

كل الأرقام التالية مقاسة فعلياً على حزمة القياس المعزولة (التفاصيل وأوامر إعادة الإنتاج في [`docs/perf/STAGE5_RESULTS.md`](docs/perf/STAGE5_RESULTS.md)):

| السيناريو (`10,000` ملاحظة) | قبل التحسين (`Stage 5`) | بعد التحسين |
| :--- | :---: | :---: |
| **الإقلاع البارد (`Cold Startup` · الوسيط)** | `309 ms` | **`203 ms`** (`min 168 ms`) |
| **قائمة `10,000` ملاحظة (16 رمية عنيفة `85 ms`)** | `9.50%` تعثر · `P90 = 57 ms` | **`0.27%` تعثر · `P90 = 14 ms` · `Slow UI = 0`** |
| **محرر ملاحظة `200,000` حرف** | `4.17%` تعثر · `P90 = 18 ms` | **`1.30–1.84%` · `P50 = 8 ms` · `P90 = 10 ms`** |
| **بصمة الذاكرة (`10,000` ملاحظة)** | — | **`TOTAL PSS = 139 MB` · `JavaHeap = 20.8 MB`** |

---

## الأمان ونموذج التهديدات

نعتمد مبدأ **الأمان القابل للتحقق بالأوامر** بدلاً من الشعارات التسويقية:
- **سياسة الأمان وأوامر التدقيق المباشرة:** [`SECURITY.md`](SECURITY.md)
- **نموذج التهديدات (ما في النطاق وما خارجه صراحةً):** [`docs/security/THREAT_MODEL.md`](docs/security/THREAT_MODEL.md)
- **خطة التحصين ومذكرة تشفير كامل الخزنة:** [`docs/security/PROTECTION_PLAN.md`](docs/security/PROTECTION_PLAN.md)
- **سياسة الخصوصية الرسمية (`Google Play`):** [https://moryjin.github.io/Vaelith/privacy.html](https://moryjin.github.io/Vaelith/privacy.html)

---

## المعمارية

</div>

```mermaid
flowchart TD
    APP[":app (Android · Kotlin · Jetpack Compose · API 36)<br/>VÆLITH Studio, 200k Sectioned Editor, Ink & PDF, Idea Forest,<br/>3D Solar System, Flashcards, ART Baseline Profile & Home Widgets"]
    UI[":core:ui<br/>VÆLITH Obsidian / Ivory / Midnight / OLED Design System & Motion"]
    DATA[":core:data<br/>Markdown Vault, Bounded DOCX (XXE Fail-Closed), Image Pixel-Bomb Validator,<br/>Knowledge Graph, SM-2, Kepler 3D & Book Compiler"]
    DB[":core:database<br/>Room SQLite v7 (Non-Destructive Migrations & NoteSummary) + DataStore"]
    SEC[":core:security<br/>AndroidKeyStore Root + PIN Composite KEK, AES-256-GCM, PBKDF2 600k & MYV3 AAD"]
    MODEL[":core:model<br/>VÆLITH 1.0 Release Registry, Domain & Celestial Models"]
    WIN["desktop-windows (C# · .NET 8 · WPF · WebView2)<br/>Origin-Locked Host Bridge, Native Session Guard, Windows DPAPI & MYV3"]

    APP --> UI & DATA & DB & SEC & MODEL
    DATA --> MODEL
    DB --> MODEL & SEC
```

<div dir="rtl" align="right">

---

## البناء والتحقق المحلي

يتطلب **`JDK 17`** و**`Android SDK (API 36)`** (ولنسخة ويندوز **`NET 8 SDK`**):

</div>

```powershell
# 1. تشغيل جميع اختبارات وحدات أندرويد (بما فيها الاختبارات الأمنية والعينات العدائية)
.\gradlew.bat :core:model:test :core:security:test :core:database:testDebugUnitTest :core:data:testDebugUnitTest :app:testDebugUnitTest

# 2. تشغيل حزمة التحقق الأمني الكاملة (اختبارات + Android Lint + aapt2 مانيفست + مصدّرات + أسرار)
powershell -ExecutionPolicy Bypass -File .\scripts\security\run_security_suite.ps1

# 3. اختبار نسخة سطح المكتب لويندوز (.NET 8)
dotnet test desktop-windows\MoriyumiDesktop.sln -c Release
```

<div dir="rtl" align="right">

---

## المطوّر والمساهمون

- **المؤسس والمعماري والمطوّر الرئيسي:** **عبدالعظيم الشريقي / موري (`Abdelazim Al-Shuraiki / Mory`)**
- **المساهمون في الأفكار والميزات:** **مروان ابلول (`Marwan Abloul`)** · **`morax21hp`** · **رانيا طلحان (`Rania Talhan`)** · **زياد مفرح (`Ziad Mofreh`)** · **ريان فلكي (`Rayan Falaki`)**
- **مكتشفو الأخطاء وتحسين الجودة:** **محمد أمين (`Mohamed Amine`)** · **موسى علي (`Moussa Ali`)**

للمساهمة في المشروع راجع [`CONTRIBUTING.md`](CONTRIBUTING.md). المشروع مرخّص تحت [`MIT License`](LICENSE).

</div>
