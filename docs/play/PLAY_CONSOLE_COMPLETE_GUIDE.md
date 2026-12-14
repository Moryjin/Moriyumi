<div dir="rtl" align="right">

# الدليل الكامل لملء جميع نماذج `Google Play Console` — تطبيق `VÆLITH` (`فاليث`)

> كل إجابة في هذا الدليل مطابقة حرفياً للكود المصدري المدمج في حزمة `vaelith-v1.0.0-play.aab` (`versionCode = 80001`، معرّف الحزمة `com.moryjin.moriyumi`، `targetSdk = 36`، **`0` إذن إنترنت**، **`12` لغة عالمية**).

---

## 1. رابط سياسة الخصوصية (`App content → Privacy policy`)

- **الرابط الحي الرسمي (تم التحقق منه `HTTP 200 OK`):**
  `https://moryjin.github.io/Vaelith/privacy.html`
- **المصدر في المستودع:** `website/privacy.html` (ثنائية اللغة عربي + إنجليزي وتغطي بالتفصيل عدم وجود إذن `INTERNET` وشرح أذونات `RECORD_AUDIO` و`POST_NOTIFICATIONS` و`USE_BIOMETRIC` و`RECEIVE_BOOT_COMPLETED`).

---

## 2. أمان البيانات (`App content → Data safety`)

| السؤال في `Google Play Console` | الإجابة الدقيقة |
| :--- | :--- |
| **Does your app collect or share any of the required user data types?** | **No (لا)** |
| السبب التقني الموثّق في الحزمة | لا يحتوي التطبيق على `android.permission.INTERNET` ولا على أي `SDK` للإعلانات أو التحليلات أو تقارير الأعطال. كل الملاحظات والتسجيلات الصوتية تبقى محلياً على جهاز المستخدم فقط. |
| هل توجد حسابات مستخدمين (`Account deletion`)؟ | **لا** — لا يتطلب التطبيق إنشاء حساب أو تسجيل دخول. |

---

## 3. الإعلانات (`App content → Ads`)

- **Does your app contain ads?** ← **No, my app does not contain ads (لا يحتوي التطبيق على إعلانات)**.

---

## 4. الوصول إلى التطبيق (`App content → App access`)

- **All functionality in my app is available without any access restrictions** ← **نعم (متاح بالكامل بدون تسجيل دخول أو قيود وصول)**.

---

## 5. تقييم المحتوى (`App content → Content rating — IARC`)

- **الفئة (`Category`):** `Utility, Productivity, Communication, or Other` (أدوات وإنتاجية).
- **الإجابة على جميع أسئلة العنف / المحتوى الحساس / القمار / التواصل بين المستخدمين / مشاركة الموقع / المشتريات الرقمية:** **No (لا)** في جميع البنود.
- **النتيجة المتوقعة:** `Everyone / PEGI 3 / 3+`.

---

## 6. الجمهور المستهدف (`App content → Target audience and content`)

- **الفئة العمرية الموصى باختيارها:** `13-15`, `16-17`, `18 and over` (تجنّب اختيار ما دون `13` سنة حتى لا يخضع التطبيق لسياسة `Designed for Families` الخاصة بألعاب الأطفال وتأخير المراجعة).
- **Appeal to children?** ← **No (لا)**.

---

## 7. الإقرارات التنظيمية الإلزامية (`App content`)

| القسم في `Play Console` | الإجابة |
| :--- | :--- |
| **News apps** (تطبيق أخبار) | **No** |
| **COVID-19 contact tracing / status apps** | **No** |
| **Government apps** (تطبيق حكومي) | **No** |
| **Financial features** (ميزات مالية) | **My app doesn't provide any financial features** |
| **Health apps** (تطبيق صحي) | **My app does not have any health features** |
| **Advertising ID** (`AD_ID`) | **No** (التطبيق لا يستخدم معرّف الإعلانات ولا `INTERNET`) |

---

## 8. تصنيف المتجر والوسوم (`Store settings`)

- **App or game:** `App`
- **Category:** `Productivity` (الإنتاجية)
- **Tags (اختر حتى 5 وسوم):** `Productivity`, `Notes`, `Offline`, `Organization`, `Writing`
- **Contact email:** بريدك الرسمي للمطور
- **Website:** `https://moryjin.github.io/Vaelith/`

---

## 9. هوية المتجر والنصوص (عربي + إنجليزي + `10` لغات إضافية)

### العربية (`ar` — اللغة الافتراضية أو المضافة)
- **اسم التطبيق (`<= 30` حرفاً):** `VÆLITH — عالم ملاحظاتك الخاص`
- **الوصف المختصر (`<= 80` حرفاً):** `استوديو ملاحظات ومعرفة محلي بالكامل بدون إنترنت، بتشفير حقيقي وتنظيم ذكي.`
- **الوصف الكامل:**

`VÆLITH` (فاليث) هو عالمك الرقمي المستقل للملاحظات والأفكار والمعرفة الشخصية — يعمل على جهازك بالكامل بدون اتصال بالإنترنت، بدون حسابات سحابية، وبدون أي إعلانات أو تتبع.

**لماذا VÆLITH؟**
- **خصوصية حقيقية بصفر إذن إنترنت:** لا يطلب التطبيق إذن الاتصال بالإنترنت أصلاً، فتبقى ملاحظاتك وتسجيلاتك وملفاتك على جهازك فقط.
- **ملاحظات سرية مشفّرة فعلياً:** تشفير قوي محمي برمز `PIN` والبصمة مع إخفاء المعاينة من التطبيقات الأخيرة عند القفل وحجب تذكيرات الملاحظات السرية.
- **استوديو كتابة وتنظيم عميق:** محرر `Markdown` متكامل، مجلدات، وسوم، قوائم مهام، لوحة `Kanban`، تقويم يومي، دفتر حبر للكتابة اليدوية، قارئ `PDF` معلّق، ومخططات بصرية.
- **رؤية معرفية ثلاثية الأبعاد:** خريطة روابط معرفية (`Knowledge Graph`)، غابة الأفكار وشجرة المهارات، والنظام الشمسي التفاعلي `3D` بمدارات كبلر الحقيقية.
- **يدعم `12` لغة عالمية مع تبديل فوري:** العربية، الإنجليزية، الإيطالية، التركية، الفرنسية، الألمانية، الصينية، اليابانية، الإسبانية، البرتغالية، الروسية، والكورية.
- **ملكية كاملة لبياناتك:** نسخ احتياطية مشفّرة (`MYV3`)، ومزامنة مجلد محلي (`SAF`)، وتصدير نظيف إلى `PDF` و`Word (.docx)` و`Markdown / Obsidian`.

تطوير: عبدالعظيم الشريقي / موري (`Abdelazim Al-Shuraiki / Mory`).

---

### English (`en-US`)
- **App Name (`<= 30` chars):** `VÆLITH — Private Notes Studio`
- **Short Description (`<= 80` chars):** `Offline-first notes, knowledge graph, and encrypted vault. Zero internet.`
- **Full Description:**

**VÆLITH** is an independent, offline-first digital universe for your notes, ideas, and personal knowledge. It runs completely on your device with no cloud accounts, no ads, and no tracking.

**Why VÆLITH?**
- **Zero-Network Privacy:** VÆLITH does not request the Android `INTERNET` permission. Your notes, voice memos, and attachments never leave your device.
- **Hardware-Backed Secret Vault:** Encrypted secret notes protected by PIN and biometrics, with Recents screen protection while locked and redacted local reminders.
- **Complete Knowledge Studio:** Rich Markdown editor, folders, tags, checklists, Kanban board, calendar journal, Ink Notebook, annotated PDF viewer, Diagram Studio, Idea Forest, 3D Kepler Solar System, Knowledge Graph, and SM-2 spaced-repetition flashcards.
- **12 Languages Built In:** Instant switching with automatic RTL/LTR across Arabic, English, Italian, Turkish, French, German, Simplified Chinese, Japanese, Spanish, Portuguese, Russian, and Korean.
- **True Ownership:** Encrypted `MYV3` backups, local `SAF` folder sync, and 1-tap export to PDF, Word (`.docx`), and Obsidian Markdown.

Built by Abdelazim Al-Shuraiki (Mory).

> لبقية اللغات الـ `10` (`it, tr, fr, de, zh-CN, ja, es, pt-BR, ru, ko`)، راجع جدول العناوين والأوصاف الجاهزة في `LOCALIZED_STORE_LISTINGS.md`.

---

## 10. خطوات الرفع الأولى (`Play App Signing` + الاختبار المغلق `14` يوماً)

1. **مفتاح التوقيع (`Play App Signing` — قرار مهم لمرة واحدة):**
   - إذا أردت أن يرقّي مستخدمو `Moriyumi 7.x` / `VÆLITH 1.0.0` (من `GitHub`) مباشرة عبر المتجر: اختر **Export and upload a key from Java keystore (`PEPK`)** وارفع مفتاحك الأصلي (بصمة `SHA-256: 19:AB:3E:7D:1B:44:A4:9F:51:D5:6B:A3:C7:C2:6D:D9:0C:B6:03:7E:19:11:34:9E:72:B5:79:0C:CA:01:70:FB`).
   - أما إن كان المتجر بداية مستقلة للمستخدمين الجدد، فيمكنك اختيار **Let Google manage and protect your app signing key** ثم رفع ملف `vaelith-v1.0.0-play.aab` مباشرة.
2. **الاختبار المغلق (`Closed testing` للحسابات الشخصية الجديدة):**
   - أنشئ مسار **Closed testing**، أضف قائمة بـ **15–20 مختبراً** (لضمان بقاء `12+` مختبراً فعالاً لمدة **14 يوماً متواصلة**).
   - ارفع ملف `01_App_Bundle/vaelith-v1.0.0-play.aab`، وارفع الأيقونة والبانر واللقطات من مجلدات `02_Graphics` و`03_Screenshots_AR` و`04_Screenshots_EN`.
   - أرسل للإصدار (`Send changes for review`) — وبعد اجتياز الـ `14` يوماً تقدّم بطلب فتح **الإنتاج (`Production`)**!

</div>
