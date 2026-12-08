<div align="center">

<img src="website/assets/icon.png" alt="Moriyumi v5.1.0 Studio Icon" width="120" height="120" />

<h1>Moriyumi — موريومي (<code>v6.0.0 «ريماي» · Remai</code>)</h1>

<p><strong>تحديث «ريماي» (<code>Remai</code>): هوية «موري غلاس» (<code>Liquid Glass</code>) · واجهة رئيسية نقية بمعيار <code>Minimum</code> (3 تبويبات + قائمة جانبية زجاجية شاملة) · مجلدات فورية وتصنيف بلمسة واحدة · نصوص توضيحية وهمية حقيقية تختفي مع أول حرف · غابة أفكار متعددة الأشجار بـ 4 أشكال (شجرة، فطيرة، هرم مقلوب، كرة 3D) مع تحديد موضع الملاحظة وإضافة الصور · إنجازات هادئة بلا مقاطعة + صالة إنجازات · ودجات الشجرة والكوكب للشاشة الرئيسية · صفر إنترنت</strong></p>

<p>
  <a href="https://github.com/Moryjin/Moriyumi/releases/latest"><img src="https://img.shields.io/badge/Download_APK-v6.0.0_Remai-7BE3FF?style=for-the-badge&logo=android&logoColor=041A24" alt="Download APK v6.0.0 Remai" /></a>
  <a href="https://moryjin.github.io/Moriyumi/"><img src="https://img.shields.io/badge/Live_Website-Interactive_Demo-4FD1B8?style=for-the-badge&logo=githubpages&logoColor=0D0F14" alt="Live Interactive Website" /></a>
  <a href="https://github.com/Moryjin/Moriyumi/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/Moryjin/Moriyumi/ci.yml?branch=main&style=for-the-badge&label=Kotlin%20CI&color=22C55E" alt="CI Status" /></a>
  <img src="https://img.shields.io/badge/Network_Permissions-0_(100%25_Offline)-22C55E?style=for-the-badge" alt="Zero Network Permissions" />
  <img src="https://img.shields.io/badge/Signing-Official_RSA--2048-E8B04A?style=for-the-badge" alt="Official Permanent Release Signing" />
  <img src="https://img.shields.io/badge/Tablet-Two--Pane_Studio-38BDF8?style=for-the-badge" alt="Tablet Two-Pane Studio" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-1E293B?style=for-the-badge" alt="MIT License" /></a>
</p>

<p>
  <a href="https://github.com/Moryjin/Moriyumi/releases/latest"><strong>تحميل الإصدار v6.0.0 «ريماي» الموقّع رسمياً (APK / AAB)</strong></a> ·
  <a href="https://moryjin.github.io/Moriyumi/"><strong>جرّب الموقع التفاعلي الحي</strong></a> ·
  <a href="README_EN.md"><strong>English README</strong></a> ·
  <a href="#المساهمون-في-الأفكار"><strong>المساهمون في الأفكار</strong></a>
</p>

<br />

<img src="docs/images/moriyumi-v51-showcase.png" alt="لقطات حقيقية من موريومي v5.1.0 — التابليت بشاشتين، الخزنة وشريط الهدف اليومي، ومؤقت الكتابة الصارم" width="100%" />

</div>

<br />

<p align="center"><img src="docs/images/divider-atelier.svg" alt="" width="100%" /></p>

<div dir="rtl" align="right">

## أبرز ما في **`Moriyumi v5.1.0`**

| الركيزة | كيف تعمل فعلياً داخل التطبيق |
| :--- | :--- |
| **مؤقت الكتابة الصارم بتحذيرات الخروج** | اضغط «بدء جلسة الكتابة» — بمجرد مغادرة التطبيق لمدة من **`1` إلى `5` دقائق** (تحددها بنفسك)، يُرسل موريومي تنبيهات محلية متكررة عبر `AlarmManager` بلا أي إنترنت تحمل **رسالتك الشخصية لنفسك** وتقدمك اليومي، وتتوقف فور عودتك للكتابة. |
| **الهدف اليومي المتصاعد والستريك** | حدّد هدفك اليومي (مثل `500` كلمة يومياً أو أي رقم بين `50` و`20,000`) مع **تصعيد تلقائي تدريجي تتحكم به بالكامل** (`+50 / +100 / +150 / +200` كلمة كل `7 / 14 / 30` يوماً منجزاً)، عدّاد ستريك حي ومكافأة `+120 XP` يومية. |
| **الحفظ التلقائي الثلاثي (`3-Layer Auto-Save`)** | حفظ فوري خلال `500ms` بعد التوقف عن الطباعة + نبض حفظ كل `15` ثانية أثناء الكتابة المتواصلة + حفظ لحظي عند إطفاء الشاشة أو الخروج (`ON_PAUSE` / `ON_STOP`) مع مؤشر حي **`✓ محفوظ تلقائياً`**. |
| **مساعد الجولة التفاعلي لأول فتح** | جولة عربية من `5` خطوات تستقبلك عند أول تشغيل لتعريفك بالخزنة والغابة والخطاطات وتضبط هدفك اليومي ورسالة العودة للكتابة فوراً — مع خيار إعادتها من الإعدادات في أي وقت. |
| **غابة الأفكار النامية (`500–1,000` كلمة)** | ازرع فكرة أساسية واحدة تنبت **شتلة** وتتوقف بانتظار التفريع، ثم فرّع منها ملاحظات مترابطة على لوحة نباتية `60fps` لتحصل على **الإزهار الفضي (`+300 XP`)** أو **الشجرة الذهبية الأسطورية (`+650 XP` + `5` ملصقات نباتية حصرية)** مع منع الحشو. |
| **استوديو الخطاطات (`PNG`) وكوكب المعرفة `3D`** | ارسم مخططات انسيابية حرة بـ `5` أشكال هندسية وأسهم مُعنونة محفوظة في `Room v4` مع تصدير **`PNG` عالي الدقة**، واستكشف روابط `[[WikiLinks]]` على كوكب ثلاثي الأبعاد دوّار بقفل راداري. |
| **استخراج `PDF · Word · TXT · MD` + `Google Drive`** | استخرج أي ملاحظة مباشرة بصيغ `PDF` عربي `RTL` و`Word (.docx)` و`.txt` و`.md`، واحفظ خزنتك كاملةً عبر **`Google Drive`** بتشفير `AES-256-GCM` عبر `FileProvider` و`SAF` دون أي إذن إنترنت! |
| **التابليت بشاشتين (`Two-Pane`) + صفحة كتابة صافية** | يختفي العنوان الداخلي فور فتح الملاحظة مع شريط قفز عائم سلس (أعلى / الفهرس / أسفل)، محرّر نصوص ضخمة يتجاوز `100,000` كلمة، وتقسيم شاشتين حقيقي على التابليت `>= 840dp`. |

---

## التوقيع الرسمي الدائم والتحقق (`RSA-2048`)

ابتداءً من **`v5.1.0`** تُوقَّع جميع ملفات `APK` و`Play AAB` رسمياً بشهادة إصدار دائمة عبر `GitHub Actions` لضمان التحديث السلس فوق النسخة المثبتة مستقبلاً دون فقدان أي ملاحظة:

- **صاحب الشهادة**: `CN=Moriyumi Studio, O=Moryjin, C=TN`
- **بصمة التوقيع الدائم (`APK v2/v3 SHA-256`)**:
  `19:AB:3E:7D:1B:44:A4:9F:51:D5:6B:A3:C7:C2:6D:D9:0C:B6:03:7E:19:11:34:9E:72:B5:79:0C:CA:01:70:FB`
- **الخصوصية**: `0` أذونات شبكة (`INTERNET` غير موجود في `AndroidManifest.xml`) و`0%` ذكاء اصطناعي سحابي.

---

## المساهمون في الميزات والأفكار

شكر وتقدير لكل من ساهم بميزاته وأفكاره وملاحظاته في تطوير تجربة **موريومي**:
- **`morax21hp`** — المساهمة في ميزات وتصميم تحديث **`v6.0.0 «ريماي» (Remai)`** (النصوص التوضيحية الوهمية، المجلدات، ترقية الشجرة والأشكال والصور وتعدد الأشجار، تهدئة الإنجازات، ودجات الشجرة والكوكب، ومعيار `Minimum`).
- **رانيا طلحان (`Rania Talhan`)** — المساهمة في الأفكار وتطوير الرؤية والتجربة.
- **زياد مفرح (`Ziad Mofreh`)** — المساهمة في الأفكار وتطوير تجربة المستخدم.
- **ريان فلكي (`Rayan Falaki`)** — المساهمة في الأفكار وتطوير الإبداع والخصائص.

### مكتشفو الأخطاء وتحسين الجودة (`Bug Hunters & QA`)
- **محمد أمين (`Mohamed Amine`)** — اكتشاف خطأ شريط القفز العائم في المحرّر والمساهمة في رفع جودة التطبيق.
- **موسى علي (`Moussa Ali`)** — اكتشاف خطأ المحرّر والمساهمة في تحسين التجربة والاستقرار.

---

## المعمارية (`6` وحدات `Kotlin` محلية `100%`)

</div>

```mermaid
flowchart TD
    APP[":app<br/>Adaptive Phone & Tablet Two-Pane Studio, Guided Tour Assistant,<br/>Strict Focus Timer (AlarmManager), 3-Layer Auto-Save, Idea Forest,<br/>Diagram Studio (PNG), 3D Knowledge Globe & 4-Format Export"]
    UI[":core:ui<br/>MoriyumiChoreography Springs, Tablet NavigationRail,<br/>4 Calibrated Themes (Amber / Obsidian / Paper / AMOLED)"]
    DATA[":core:data<br/>IdeaTreeGrowthEngine, MoriyumiDiagramEngine, Daily Goal & Escalation Engine,<br/>MoriyumiKnowledgeEngine, Streaming DOCX RTL & Obsidian ZIP"]
    DB[":core:database<br/>Room SQLite v4 (MIGRATION_1_2, 2_3, 3_4: Diagrams & Trees)<br/>+ Atomic DataStore (Focus Timer, Daily Goal Streak & Tour State)"]
    SEC[":core:security<br/>PBKDF2WithHmacSHA256 (120k), BiometricPrompt & AES-256-GCM Backups"]
    MODEL[":core:model<br/>Domain Models, 105-Sticker Catalog (5 Tree Rewards) & Zero-Alloc Word Counter"]

    APP --> UI & DATA & DB & SEC & MODEL
    UI --> MODEL
    DATA --> DB & SEC & MODEL
    DB --> MODEL
    SEC --> MODEL
```

<p align="center"><img src="docs/images/divider-atelier.svg" alt="" width="100%" /></p>

<div dir="rtl" align="right">

## البناء والاختبار محلياً

يتطلب المشروع `JDK 17` و`Android SDK (API 35)`:

</div>

```bash
# تشغيل جميع اختبارات الوحدات (الهدف اليومي والتصعيد، شجرة الأفكار، الخطاطات، 105 ملصق، DOCX RTL، والنسخ الاحتياطي)
./gradlew :core:model:test :core:security:test :core:database:testDebugUnitTest :core:data:testDebugUnitTest :app:testDebugUnitTest

# بناء حزمة Android APK و Google Play AAB
./gradlew :app:assembleRelease :app:bundleRelease
```

<div dir="rtl" align="right">

## التحميل والترخيص

- **أحدث إصدار موقّع رسمياً (`v5.2.0`)**: حمّل `moriyumi-v5.2.0-kotlin.apk` أو `moriyumi-v5.2.0-play.aab` مع بصمات `SHA-256` من [صفحة الإصدارات](https://github.com/Moryjin/Moriyumi/releases/latest).
- **الموقع التفاعلي**: [https://moryjin.github.io/Moriyumi/](https://moryjin.github.io/Moriyumi/)
- **الترخيص**: مفتوح المصدر تحت رخصة [`MIT License`](LICENSE).

</div>
