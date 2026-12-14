# VÆLITH 1.0.0 «رين» — Google Play Store Readiness Package (Stage P)

<div dir="rtl" align="right">

هذه الوثيقة تجمع كل متطلبات النشر الرسمية على متجر `Google Play` لإصدار `VÆLITH 1.0.0 «رين»` (الترقية السلسة فوق `Moriyumi` مع الحفاظ على المعرّف `com.moryjin.moriyumi` ورقم البناء `versionCode = 80000`).

---

## 1. هوية المتجر والنصوص التسويقية

### النسخة العربية (اللغة الافتراضية)
- **اسم التطبيق (حد أقصى 30 حرفاً):** `VÆLITH — عالم ملاحظاتك الخاص` (28 حرفاً)
- **الوصف المختصر (حد أقصى 80 حرفاً):** `استوديو ملاحظات ومعرفة محلي بالكامل بدون إنترنت، بتشفير حقيقي وتنظيم ذكي.` (73 حرفاً)
- **الوصف الكامل:**

`VÆLITH` (المعروف سابقاً باسم `Moriyumi`) هو عالمك الرقمي المستقل للملاحظات والأفكار والمعرفة الشخصية — يعمل على جهازك بالكامل بدون اتصال بالإنترنت، بدون حسابات سحابية، وبدون أي إعلانات أو تتبع.

**لماذا VÆLITH؟**
- **خصوصية حقيقية بدون إذن إنترنت:** لا يطلب التطبيق إذن الاتصال بالإنترنت أصلاً، فتبقى ملاحظاتك وتسجيلاتك وملفاتك على جهازك فقط.
- **ملاحظات سرية مشفرة فعلياً:** تشفير `AES-256-GCM` مدعوم بـ `AndroidKeyStore` مع حماية رمز `PIN` والمصادقة الحيوية وقفل فوري وإشعارات محجوبة للملاحظات السرية.
- **تحرير وتنظيم عميق:** محرر `Markdown` متكامل، مجلدات، وسوم، قوائم مهام، لوحة `Kanban`، تقويم يومي، ومخططات ودفتر حبر وملفات `PDF`.
- **رؤية معرفية متعددة الأبعاد:** خريطة روابط معرفية (`Knowledge Graph`)، غابة الأفكار، الكون الشمسي للكواكب والملاحظات، وبطاقات استذكار بالتكرار المتباعد.
- **نسخ احتياطي مشفر وتصدير حر:** نسخ احتياطية مشفرة بصيغة `MYV3` (متوافقة مع `MYV2`)، ومزامنة مجلد محلي (`SAF`) وتصدير نظيف إلى `Obsidian / Markdown`.

تطوير: عبدالعظيم الشريقي / موري (`Abdelazim Al-Shuraiki / Mory`).

---

### English Listing
- **App Name (<= 30 chars):** `VÆLITH — Private Notes Studio` (29 chars)
- **Short Description (<= 80 chars):** `Offline-first notes, knowledge graph, and encrypted vault. Zero internet.` (73 chars)
- **Full Description:**

**VÆLITH** (formerly **Moriyumi**) is an independent, offline-first digital universe for your notes, ideas, and personal knowledge. It runs completely on your device with no cloud accounts, no ads, and no tracking.

**Core Pillars:**
- **Zero-Network Privacy:** VÆLITH does not request the Android `INTERNET` permission. Your notes, attachments, and voice memos never leave your device.
- **Hardware-Backed Secret Notes:** Authenticated `AES-256-GCM` encryption protected by `AndroidKeyStore`, `PBKDF2-HMAC-SHA256` PIN derivation, biometric unlock, Recents screen protection on Android 13+ while locked, and redacted local reminder notifications.
- **Complete Knowledge Studio:** Rich Markdown editor, folders, tags, checklists, Kanban board, calendar journal, Ink Notebook, PDF annotations, Diagram Studio, Idea Forest, Knowledge Graph, Solar System workspace, and spaced-repetition flashcards.
- **Full Ownership:** Encrypted `MYV3` backups (backward-compatible with `MYV2`), local `SAF` folder sync, and clean Markdown / Obsidian export.

Built by Abdelazim Al-Shuraiki (Mory).

---

## 2. نموذج أمان البيانات (`Google Play Data Safety`)

| السؤال في `Play Console` | الإجابة الدقيقة والمطابقة للكود |
| :--- | :--- |
| هل يجمع التطبيق أو يشارك أي بيانات مستخدم مطلوبة؟ | **لا (`No`)** — التطبيق لا يحتوي أصلاً على إذن `android.permission.INTERNET` ولا يتضمن أي `SDK` للتحليلات أو الإعلانات أو تقارير الأعطال. |
| هل توجد حسابات مستخدمين؟ | **لا (`No`)** — تطبيق محلي بالكامل (`Offline-First`). |
| هل يطلب إذن `RECORD_AUDIO`؟ | **نعم** — يُستخدم محلياً فقط عند تسجيل ملاحظة صوتية داخل الجهاز ولا يُرفع أبداً، وموضّح صراحةً في `website/privacy.html`. |
| رابط سياسة الخصوصية الرسمي | `https://moryjin.github.io/Vaelith/privacy.html` (المصدر: `website/privacy.html`). |

---

## 3. تقييم المحتوى والأصول المرئية (`Assets & Compliance`)

- **تقييم المحتوى (`IARC Content Rating`):** أداة إنتاجية وملاحظات شخصية بدون محتوى مستضاف أو تواصل شبكي (`Everyone / PEGI 3`).
- **الأيقونة عالية الدقة (`512×512 PNG`):** `brand/vaelith/vaelith-play-store-512.png`
- **صورة المتجر الترويجية (`1024×500 PNG`):** `brand/vaelith/vaelith-feature-graphic-1024x500.png` (والمصدر المتجهي `brand/vaelith/vaelith-feature-graphic-1024x500.svg`)
- **توافق `API 36` وصفحات `16 KB`:**
  - `compileSdk = 36`, `targetSdk = 36` (متوافق مع متطلبات `Google Play` لأندرويد 16).
  - التطبيق مكتوب بـ `Kotlin` نقي دون مكتبات `.so` محلية مخصصة غير متوافقة مع `16 KB`.
- **حزمة النشر (`AAB`):**
  - يُبنى عبر `./gradlew :app:bundleRelease` مع تزويد `MORIYUMI_KEYSTORE_PATH` وبيانات التوقيع الإنتاجية (التوقيع يفشل تلقائياً بدونها وفق `SEC-04`).

---

## 4. قرار التوقيع `D2` (`Play App Signing` + نسخ احتياطي مزدوج)

قبل أول رفع لحزمة `AAB` على `Google Play Console`:
1. **النسخ الاحتياطي الإلزامي المزدوج (`D2`):** احتفظ بنسختين مشفرتين خارج جهاز التطوير (مثل وحدة تخزين خارجية مشفرة + مدير كلمات مرور غير متصل) لملف الـ `keystore` الإنتاجي و`storePassword` و`keyAlias` و`keyPassword`.
2. **الحفاظ على الترقية السلسة لمستخدمي `Moriyumi 7.x`:**
   - عند تفعيل `Play App Signing` لأول مرة في `Play Console`، اختر **رفع المفتاح الحالي (`Export and upload a key from Java keystore` عبر أداة `PEPK`)** بدلاً من السماح لـ Google بتوليد مفتاح جديد.
   - بعدها قم بتوليد **مفتاح رفع (`Upload Key`)** منفصل واستخدمه في `GitHub Actions` (بصمة التحقق في CI تطابق `Upload Key`).
   - لا يمكن التراجع عن هذا الاختيار بعد أول نشر؛ التحقق منه قبل الرفع يحمي ترقية كل مستخدمي `7.x`.

---

## 5. قائمة إطلاق الاختبار المغلق `D4` (15–20 مختبراً لمدة 14 يوماً)

للحسابات الشخصية الجديدة على `Google Play`، يتطلب الوصول للإنتاج مشاركة **12 مختبراً على الأقل** لمدة **14 يوماً متواصلة** في مسار **الاختبار المغلق (`Closed Testing`)** (الاختبار الداخلي لا يُحتسب):

- [ ] إنشاء `Google Group` أو قائمة بريدية تضم **15–20 مختبراً** (لضمان هامش أمان في حال انسحاب أي مختبر).
- [ ] تفعيل `Play App Signing` بالخيار الصحيح (`D2`) ورفع أول حزمة `AAB` موقّعة إلى مسار `Closed Testing`.
- [ ] نشر رابط `website/privacy.html` على `GitHub Pages` وإدخاله في `App content → Privacy policy`.
- [ ] إكمال نماذج `Data safety` و`Content rating` و`Target audience` و`App access`.
- [ ] التحقق من تثبيت المختبرين للتطبيق وفتحه وتجربة التحديثات المتتابعة خلال فترة الـ 14 يوماً قبل تقديم طلب `Production access`.

</div>
