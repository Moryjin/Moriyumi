<div dir="rtl" align="right">

# خطة الحماية والتحصين الشامل — `Stage 3P` (`Android`)

> **البوابة:** `GATE A` (**موقوفة بانتظار موافقة المستخدم — صفر تعديلات كود قبل الاعتماد**).  
> **المرجعيات المدقّقة مقابل الكود الفعلي:** `AUDIT_STAGE1.md` (`SEC-03`–`SEC-07`, `SEC-09`, `CRASH-01`, `DATA-03`, `DATA-04`) + فحص مباشر لملفات `app/` و`core/` و`.github/workflows/`.  
> **القواعد الثابتة:** لا إذن `INTERNET` · اختبار فاشل أولاً (`Test-First`) لكل إصلاح · بقاء البيانات دون فقدان · **لا `FLAG_SECURE` في أي مكان** (السماح بلقطات الشاشة مع إخفاء معاينة التطبيقات الأخيرة فقط عبر `setRecentsScreenshotEnabled` على `API 33+`) · أجهزة الاختبار فقط (`bench`/`debug` مع `-s <SERIAL>` والاختبارات التخريبية على `A10s`/المحاكي فقط) · لا ادعاءات غير قابلة للقياس.

---

## 1. مطابقة بنود `AUDIT_STAGE1.md` (`SEC-04` – `SEC-07` وبنود أندرويد) مقابل الكود الحالي

| المعرّف | الحالة الفعلية المؤكدة في الكود الحالي | ما تبقّى ضمن `Stage 3P` |
| :--- | :--- | :--- |
| **`SEC-03`** (تشفير الملاحظات السرية) | **منفّذ في `PR #2`:** `AES-256-GCM` بجذر `AndroidKeyStore` + عامل `PIN`، حجب الواجهة/التصدير/البحث، واختبار `Sec03SecretNoteDiskLeakTest`. | استكمال اختبار مسح البايتات في `DB/WAL/cache/files` ضمن حزمة التحقق (`scripts/security/`). |
| **`SEC-04`** (التوقيع و`CI/CD`) | **منفّذ جزئياً في `PR #2`:** فشل فوري لـ `release` دون `MORIYUMI_KEYSTORE_PATH` مع `-PallowUnsignedReleaseCi=true`، وتثبيت `ci.yml` بـ `SHA`، و`SHA256SUMS.txt` في `publish-android-release.yml`. | إضافة بوابة `CI` تفشل عند وجود `INTERNET` في المانيفست المدمج + `gradle/verification-metadata.xml` (`SHA-256`) + فحص `CVE` (`OSV`) + فحص الأسرار في تاريخ Git + التحقق من تثبيت `SHA` في بقية الـ workflows. |
| **`SEC-05`** (المدخلات العدائية) | **منفّذ جزئياً في `PR #2`:** `MoriyumiDocxEngine` محدود بـ `20 MB` / `2,000` مدخل و`EntityResolver` رافض؛ `MoriyumiViewModel` يضع حدود حجم `50/25/15 MB`. | إزالة `runCatching` الصامت عن ميزات `XXE` ليصبح الفشل آمناً؛ تقييد دفق `MoriyumiPdfEngine` حتى لو عاد حجم الـ `URI` بـ `-1` + حد أحرف؛ فحص `BitmapFactory.inJustDecodeBounds` + magic bytes ضد قنابل فك الضغط في الصور؛ تحصين استيراد `SAF Markdown` (اجتياز المسار/الروابط الرمزية/الحدود)؛ وتوسيع اختبارات الحالات المفخخة (`fixtures`) لـ `DOCX`/`PDF`/الصور/`MYV2`/`MYV3`/`SAF`. |
| **`SEC-06`** (خصوصية الإشعارات والويدجت والتصدير) | **منفّذ جزئياً في `PR #2`:** إخفاء الملاحظات `isSecretLocked` في التذكيرات والويدجت وتصدير `Obsidian ZIP`. | الويدجت (`StickyNote` و`VisualWidgets`) والإشعارات لا تخفي الملاحظات العادية عند تفعيل **قفل التطبيق العام (`securityEnabled`)** — يجب تعميم التعتيم عند تفعيل القفل العام أيضاً. |
| **`SEC-07`** (قفل التطبيق والـ `FLAG_SECURE`) | **منفّذ جزئياً مع تعارض صريح:** ومضة البداية محلولة (`!isSettingsLoaded`)، والتأخير المتصاعد محفوظ في `DataStore`، **لكن `MainActivity.kt:130-136` و`SettingsVaultAndOrganizeScreens.kt:478` ما زالا يفعّلان `FLAG_SECURE`!** | **إزالة `FLAG_SECURE` بالكامل** واستبدالها بـ `setRecentsScreenshotEnabled(false)` (على `API 33+` عند القفل فقط)؛ إضافة مستمع `ACTION_SCREEN_OFF` للقفل الفوري عند إطفاء الشاشة؛ وتحسين مقاومة التلاعب بساعة النظام في مؤقت القفل المتصاعد. |
| **`CRASH-01`** (`FileProvider`) | **منفّذ في `PR #2`:** `moriyumi_file_paths.xml` محصور في `cacheDir/exports/` فقط، و`PdfViewer`/`QuoteCard` يكتبان فيه. | إضافة اختبار آلي يؤكد نجاح مشاركة `PDF` وبطاقة الاقتباس ورفض `FileProvider` لأي ملف خارج `cacheDir/exports/` (`filesDir`, `databases`, جذر `cacheDir`). |
| **`SEC-09`** (`MYV2`/`MYV3` والحافظة) | **منفّذ جزئياً في `PR #2`:** غلاف `MYV3` مع `AAD` و`600k` PBKDF2 وفحص `IV`/`Tag`. | إضافة اختبارات حالات عدائية للنسخ (بتر، دورات خارج النطاق، حقول عملاقة، عبث بالترويسة)؛ ووسم نسخ مفتاح الاسترداد بـ `EXTRA_IS_SENSITIVE` وتوثيق سياسة الحافظة. |

---

## 2. خطة العمل المفصّلة لطبقات الحماية العشر (`RC1` مقابل `Later`)

| الرقم | الطبقة | الإجراء الهندسي المحدد | الملفات المستهدفة | الوسم | الجهد التقديري | اختبار الانحدار (`Test-First`) |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **P3-01** | **1. قفل التطبيق (`App Lock`)** | **حذف `FLAG_SECURE` من كل التطبيق** (`MainActivity`، الإعدادات، `MoriyumiStorage`) واستبداله بـ `setRecentsScreenshotEnabled(false)` على `API 33+` عند تفعيل القفل فقط؛ إبقاء لقطات الشاشة مسموحة دائماً. | `MainActivity.kt`, `SettingsVaultAndOrganizeScreens.kt`, `MoriyumiStorage.kt` | **`RC1`** | `S` (ساعة) | اختبار وحدة/تجميع يفشل إذا وُجدت `FLAG_SECURE` في الشيفرة + اختبار `Activity` للتحقق من `setRecentsScreenshotEnabled`. |
| **P3-02** | **1. قفل التطبيق (`App Lock`)** | تسجيل مستمع `ACTION_SCREEN_OFF` (ديناميكي أثناء تشغيل النشاط) لضمان القفل الفوري عند إطفاء الشاشة عند تفعيل القفل، وتحصين عداد `pinLockoutUntilMs` ضد تقديم ساعة الجهاز باستخدام مرجع رتيب (`elapsedRealtime`) محفوظ. | `MainActivity.kt`, `MoriyumiViewModel.kt`, `MoriyumiSecurityEngine.kt` | **`RC1`** | `M` (2 ساعة) | اختبار وحدة لتقديم ساعة الجهاز + اختبار قفل الخلفية وإطفاء الشاشة وعدم ظهور أي محتوى قبل المصادقة. |
| **P3-03** | **1. الويدجت والإشعارات مع القفل** | عند `settings.securityEnabled == true`، عرض نص عام محجوب في `MoriyumiStickyNoteWidget` و`MoriyumiVisualWidgets` وإشعارات `NoteReminderReceiver` (بلا عناوين أو مقتطفات)، ومسح نصوص المعاينة من `SharedPreferences` الخاصة بالويدجت فور تفعيل القفل. | `MoriyumiStickyNoteWidget.kt`, `MoriyumiVisualWidgets.kt`, `NoteReminderReceiver.kt`, `MoriyumiViewModel.kt` | **`RC1`** | `M` (2 ساعة) | اختبارات وحدة تثبت خلو `SharedPreferences` للويدجت ومحتوى الإشعار من العناوين/المتن عند `securityEnabled = true`. |
| **P3-04** | **2. المانيفست والمكونات** | إضافة `android:dataExtractionRules="@xml/data_extraction_rules"` و`android:fullBackupContent="@xml/backup_rules"` (استثناء كامل لكل القواعد والتفضيلات والملفات) و`android:usesCleartextTraffic="false"` في `AndroidManifest.xml`؛ التحقق من `debuggable=false` في `release` و`FLAG_IMMUTABLE` في كل `PendingIntent`. | `AndroidManifest.xml`, `res/xml/data_extraction_rules.xml`, `res/xml/backup_rules.xml` | **`RC1`** | `S` (ساعة) | سكربت فحص المانيفست المدمج (`aapt2 dump xmltree`) يقارن مقابل قائمة سماح معتمدة. |
| **P3-05** | **2. تحصين `ACTION_SEND` والـ `Intents`** | التحقق الصارم في `MainActivity.handleWidgetIntent` و`MoriyumiViewModel`: حد حجم `EXTRA_TEXT` (`≤ 2 MB`) و`EXTRA_SUBJECT` (`≤ 512` حرف)، رفض `file://` و`URI` الخاصة بالتطبيق نفسه في `ACTION_SEND`, فحص `MIME` الفعلي عبر `ContentResolver.getType`، التحقق من صيغة `EXTRA_OPEN_NOTE_ID`، وتعليق تنفيذ أي `ACTION_SEND` حتى اجتياز شاشة القفل. | `MainActivity.kt`, `MoriyumiViewModel.kt` | **`RC1`** | `M` (2–3 ساعات) | اختبارات وحدة لحمولات `Intent` عملاقة و`file://` و`MIME` مزور + fuzzing على المحاكي فقط. |
| **P3-06** | **3. حصر `FileProvider` (`CRASH-01`)** | تأكيد حصر `moriyumi_file_paths.xml` في `cacheDir/exports/` فقط، وإضافة `ClipData` لصلاحية القراءة فقط، وكتابة اختبار يثبت نجاح مشاركة `PDF` وبطاقة الاقتباس ورفض الوصول لأي ملف خارج `exports/`. | `MoriyumiNoteTools.kt`, اختبارات جديدة في `app/src/test` أو `androidTest` | **`RC1`** | `S` (ساعة) | اختبار `FileProviderPathConfinementTest` (يسمح بـ `exports/a.pdf` و`exports/q.png` ويرفض `databases/moriyumi_db` و`files/moriyumi_media/x.png`). |
| **P3-07** | **4. حدود المدخلات العدائية (`Fixtures`)** | 1) `DOCX`: فشل آمن عند تعذر تفعيل ميزات `XXE` + فحص `Zip-Slip` صريح (`..`, `/`, `\`).<br>2) `PDF`: غلاف `BoundedInputStream` (`50 MB`) + حد صفحات (`400`) وحد أحرف (`4M`) داخل `MoriyumiPdfEngine`.<br>3) صور: فحص magic bytes + `BitmapFactory.inJustDecodeBounds` (`≤ 4096×4096` / `≤ 25 MP`) ضد قنابل فك الضغط.<br>4) نسخ `MYV2`/`MYV3`: التحقق من الحدود والدورات والبتر دون استيراد جزئي.<br>5) `SAF Markdown`: رفض اجتياز المسار والروابط الرمزية والملفات العملاقة (`> 15 MB`) دون استيراد جزئي. | `MoriyumiDocxEngine.kt`, `MoriyumiPdfEngine.kt`, `MoriyumiViewModel.kt`, `MoriyumiSecurityEngine.kt`, `MoriyumiMarkdownVaultEngine.kt` | **`RC1`** | `L` (4–5 ساعات) | حزمة اختبارات وحدة مبنية على عينات عدائية (`HostileInputFixturesTest`: zip bomb، zip-slip، XXE، PDF معطوب/ضخم، قنبلة PNG، نسخة MYV3 مبتورة/دورات خبيثة، SAF traversal). |
| **P3-08** | **5. نظافة البيانات المؤقتة والحافظة** | 1) تنظيف مجلد `cacheDir/exports/` تلقائياً عند إقلاع التطبيق (حذف أي ملف مؤقت أقدم من `10` دقائق أو بعد اكتمال المشاركة).<br>2) التأكد من بقاء كل الصور/الصوت/الحبر في `filesDir` والمصغّرات في `cacheDir` فقط.<br>3) وسم نسخ مفتاح الاسترداد بـ `ClipDescription.EXTRA_IS_SENSITIVE = true` (`API 33+`) + توثيق سياسة الحافظة (لا مسح تلقائي لنسخ المستخدم العادي؛ وسم حساس لمفتاح الاسترداد فقط). | `MoriyumiNoteTools.kt`, `MainActivity.kt`, `SettingsVaultAndOrganizeScreens.kt` | **`RC1`** | `S` (1.5 ساعة) | اختبار وحدة لتنظيف `cacheDir/exports/` واختبار خلو `DataStore`/`SharedPreferences` من الأسرار الصريحة. |
| **P3-09** | **6. السجلات (`Logging`) وتقليص `R8`** | إضافة قاعدة `-assumenosideeffects` لـ `android.util.Log` (`v`, `d`, `i`) في `app/proguard-rules.pro` لتجريد أي تسجيل تشخيصي من المكتبات العابرة في `release` و`benchmark`، مع حارس يمنع إضافة `Log.` يحمل بيانات حساسة. | `app/proguard-rules.pro` | **`RC1`** | `S` (30 دقيقة) | اختبار تجميع `benchmark` وفحص غياب `Log.v/d/i` وغياب أي SDK تحليلات/أعطال. |
| **P3-10** | **7. تدقيق الأذونات و`Data Safety`** | تشغيل `aapt2 dump permissions` على `APK` المدمج وتوثيق كل إذن وسببه؛ إضافة حوار شرح (`Rationale`) واضح قبل طلب `RECORD_AUDIO`؛ والتأكد من معالجة رفض `POST_NOTIFICATIONS` بهدوء؛ وربط الجدول مباشرة بـ `docs/play/STORE_LISTING.md`. | `NotesAndEditorScreens.kt`, `docs/security/PROTECTION_PLAN.md`, `docs/play/STORE_LISTING.md` | **`RC1`** | `S` (1.5 ساعة) | سكربت فحص أذونات المانيفست المدمج مقارنةً بقائمة سماح صارمة. |
| **P3-11** | **8. سلسلة التوريد و`CI`** | 1) بوابة `CI` تفشل إذا ظهر `android.permission.INTERNET` في المانيفست المدمج لـ `release`.<br>2) توليد وتفعيل `gradle/verification-metadata.xml` (`SHA-256`).<br>3) إضافة فحص `CVE` للاعتماديات في `CI` (`OSV-Scanner` أو `dependency-review`).<br>4) تثبيت `SHA` في كافة ملفات `.github/workflows/*.yml` وفحص تسريب الأسرار في التاريخ.<br>5) توليد `SBOM` مبسّط (`CycloneDX`) إن كانت كلفته في البناء `< 15` ثانية. | `.github/workflows/*.yml`, `gradle/verification-metadata.xml` | `P3-11a` (`INTERNET` gate + workflow SHAs + secret scan): **`RC1`**<br>`P3-11b` (`verification-metadata.xml` + `OSV` + `SBOM`): **`Later` (ما بعد `RC1` أو مباشرة قبل الإنتاج)** | `M` (3 ساعات) | تشغيل فعلي في `CI` وإثبات الفشل عند حقن إذن `INTERNET` تجريبياً. |
| **P3-12** | **حزمة التحقق (`scripts/security/`)** | إنشاء سكربتات `PowerShell` قابلة لإعادة التشغيل: `dump_and_diff_manifest.ps1`، `check_exported_components.ps1`، `fuzz_intents_emulator.ps1` (**المحاكي فقط** مع `monkey` وحمولات مشوّهة)، `scan_bench_disk_bytes.ps1` (بحث بايتات في `DB/WAL/cache/files` على `.bench`)، و`run_security_suite.ps1`. | `scripts/security/*.ps1`, `SECURITY.md`, `README.md` | **`RC1`** (المانيفست والمصدّرة والبايتات)<br>**`Later`** (`fuzz_intents_emulator.ps1` + `detekt`) | `M` (3 ساعات) | تشغيل فعلي لكل سكربت وتوثيق أوامره ومخرجاته في `SECURITY.md` و`README.md`. |

---

## 3. جدول الأذونات المدمجة المتوقعة وربطها بنموذج `Google Play Data Safety` (الطبقة 7)

*(يُتحقق منه فعلياً عبر `aapt2 dump permissions` على `app-benchmark.apk` و`app-release.apk` عند التنفيذ)*:

| الإذن | المصدر | الغرض الحصري على الجهاز | مطابقة `Google Play Data Safety` |
| :--- | :--- | :--- | :--- |
| `android.permission.RECORD_AUDIO` | `app/AndroidManifest.xml` | تسجيل ملاحظات صوتية محلية فقط بعد ضغط المستخدم وقبول حوار الشرح (`Rationale`). | لا يُجمع ولا يُشارك (`Audio` محفوظ محلياً فقط، ولا إذن `INTERNET`). |
| `android.permission.USE_BIOMETRIC` | `app/AndroidManifest.xml` | فتح القفل و`CryptoObject` لمفتاح الملاحظات السرية عبر بصمة الجهاز. | لا يصل التطبيق لأي بيانات حيوية خام. |
| `android.permission.POST_NOTIFICATIONS` | `app/AndroidManifest.xml` | عرض التذكيرات المحلية (محجوبة المحتوى عند القفل أو للسرية). | محلي بالكامل؛ الرفض يُعالج برسالة هادئة دون تعطل. |
| `android.permission.RECEIVE_BOOT_COMPLETED` | `app/AndroidManifest.xml` | إعادة جدولة التذكيرات المحلية بعد إعادة تشغيل الهاتف (`NoteReminderReceiver`). | محلي بالكامل؛ لا جمع بيانات. |
| `com.moryjin.moriyumi.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | `AndroidX Core` (تلقائي) | حماية داخليّة للـ dynamic receivers على `Android 13+`. | إذن حماية داخلي للنظام فقط. |
| **`android.permission.INTERNET`** | **غير موجود (محظور بـ `CI` gate)** | **لا يوجد أي اتصال شبكي.** | **لا يجمع ولا يرسل أي بيانات عبر الشبكة.** |

---

## 4. مذكرة القرار الهندسي — تشفير كامل الخزنة (`Whole-Vault Encryption Decision Memo` — البند 9)

> **الحالة:** مذكرة قرار فقط — **لا يُنفّذ أي تشفير لكامل الخزنة قبل موافقة المستخدم الصريحة.**

### الخياران المقارنان

| معيار التقييم | الخيار أ: تشفير كل حقل بـ `AES-256-GCM` لكل الملاحظات (`Per-Field All Notes`) | الخيار ب: تشفير قاعدة البيانات بالكامل عبر `SQLCipher for Android` (`4.6.x+`) |
| :--- | :--- | :--- |
| **مكسب نموذج التهديد (`Threat-Model Gain`)** | يحمي `title` و`content` و`excerpt` للملاحظات العادية عند استخراج `moriyumi_db`، **لكنه يُبقي البيانات الوصفية مكشوفة** (أسماء المجلدات والوسوم، عدد الملاحظات، الطوابع الزمنية، وبنية الجداول) ما لم تُشفّر كل الجداول أيضاً. | يحمي **ملف `moriyumi_db` وملف `WAL` بالكامل** بما يشمل كل الملاحظات والمجلدات والوسوم والبطاقات واللقطات وفهارس `FTS` والصفحات المحذوفة (`slack space`) ضد الاستخراج غير المصرح به. |
| **تكلفة المكتبة الأصلية (`Native Library`)** | **صفر** (كود `Kotlin` + `JCA` مدمج في أندرويد؛ لا زيادة في حجم الـ `APK`). | يضيف `libsqlcipher.so` (~`3.5–5 MB` لكل `ABI`، نحو `1.8 MB` في تنزيل `AAB` لكل جهاز)، واعتمادية `C/JNI` خارجية تحتاج تحديثات أمنية دورية. |
| **دعم صفحات `16 KB` (إلزامي في `Play`)** | **مدعوم تلقائياً دون أي مخاطرة** (لا ملفات `.so` مخصصة). | يتطلب `net.zetetic:sqlcipher-android:4.6.1+` المبنية بمحاذاة `LOAD 16 KB` (`ELF p_align = 0x4000`) مع فحصها في `CI` عبر `llvm-objdump` / `zipalign`. |
| **البحث (`SQL LIKE` / `SQLite FTS`) والفرز** | **يكسر البحث والفرز في `SQL` بالكامل!** لا يمكن تشغيل `searchActiveNoteIds(LIKE)` أو `FTS5` على نصوص مشفّرة؛ يضطرك إما لفك تشفير `10,000` ملاحظة في الذاكرة (كارثة على `A10s`) أو لبناء فهرس أعمى معقّد يُسرّب تكرار الكلمات. | **يعمل `SQL` و`FTS5` والفهارس و`NoteSummary` بشكل طبيعي تماماً** داخل القاعدة المشفرة دون أي كسر لمعمارية `H1`! |
| **مخاطرة الترحيل (`Migration Risk`)** | منخفضة تقنياً (نفس ملف `moriyumi_db` وتشفير تدريجي بالخلفية)، لكنها تعيد فتح مخاطر أداء القوائم والبحث. | متوسطة إلى عالية: تتطلب تحويل قاعدة نصية موجودة (`moriyumi_db`) إلى قاعدة مشفرة عبر `sqlcipher_export()` إلى ملف مؤقت والتحقق من التكامل ثم استبدال ذرّي مع خطة تراجع (`rollback`) واختبارها على `10,000` ملاحظة حتى لا يُفقد أي سجل عند انقطاع الطاقة. |
| **زمن الفتح على هاتف ضعيف (`Samsung Galaxy A10s` · `Helio P22` · `2 GB RAM`)** | اشتقاق مفتاح `PBKDF2 600k` لمرة واحدة (`~650–900 ms` على `Helio P22`) + فك تشفير `10,000` ملخص عند كل فتح قائمة (`~250–600 ms` إضافية + ضغط `GC` على `2 GB RAM`). | اشتقاق مفتاح `PBKDF2 600k` مرة واحدة فقط عند الفتح + تمرير مفتاح `256-bit` خام بصيغة `x'...'` لـ `SQLCipher` (يتجاوز `KDF` الداخلي لـ `SQLCipher` فيفتح القاعدة في **`< 25 ms`**!) مع عبء قراءة صفحات إضافي طفيف (`~5–12%` فقط)، ويبقى `JavaHeap` منخفضاً كما في `H1`! |

### التوصية الهندسية الصريحة
1. **لإصدار `RC1 / v1.0.0` (الآن):** **لا ننفّذ تشفير كامل الخزنة.** نكتفي بالتشفير الفعلي الموجود للملاحظات السرية (`SEC-03`: `AES-256-GCM` بجذر `Keystore + PIN`) + تحصين `Stage 3P` الكامل (القفل، منع التسرب، عزل `FileProvider`، وحدود المدخلات العدائية). هذا يحقق حماية قوية للمحتوى الحساس بصفر مخاطرة ترحيل وبأعلى سلاسة على `Samsung A10s` وبلا أي `.so` جديدة قبل الاختبار المغلق.
2. **إذا قرّرتَ لاحقاً (`v1.1+`) تفعيل تشفير كامل الخزنة:** **اعتمد `SQLCipher 4.6.1+` (المحاذي لـ `16 KB`) مع تمرير مفتاح خام `256-bit` مشتق من `AndroidKeyStore + PIN`** — ولا تعتمد التشفير الفردي لكل الحقول، لأن الأخير يدمّر أداء البحث و`H1` على الأجهزة الضعيفة مثل `A10s`.

---

## 5. بوابة الموافقة `GATE A` — قراراتك المطلوبة قبل كتابة أي سطر كود

1. **اعتماد `THREAT_MODEL.md` و`PROTECTION_PLAN.md`** (وبشكل خاص: إزالة `FLAG_SECURE` فوراً واستبدالها بـ `setRecentsScreenshotEnabled(false)` على `API 33+`، وحجب الويدجت والإشعارات عند تفعيل قفل التطبيق العام).
2. **حسم قرار البند 9 (تشفير كامل الخزنة):** هل تؤيد التوصية بإبقاء التشفير للملاحظات السرية فقط في `RC1 / v1.0.0` وتأجيل `SQLCipher 4.6.1+` لـ `v1.1+`؟
3. **حسم أولوية البند `P3-11b` (`gradle/verification-metadata.xml` + `OSV` + `SBOM`):** هل نبقيه `Later` بعد `RC1` أم ندمجه الآن مع `RC1`؟
4. **تنسيق الفرع مع `Stage 5`:** لدينا حالياً فرع `feat/stage5-perf` يحمل التحسينات المثبتة (`H1`, `EXTRA-02`, `H4`, `H8`, `H5/H3/H2`, `H7`, و`H6/H9` التي حققت `0.27%` jank على 16 رمية عنيفة!) — هل نكمل `Stage 3P` في فرع منفصل فوق `main` بعد اعتمادك لـ `GATE A`، أو ننهي توثيق `PR #6` لـ `Stage 5` أولاً ثم نبدأ `Stage 3P`؟

</div>
