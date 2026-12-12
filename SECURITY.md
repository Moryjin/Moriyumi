<div dir="rtl" align="right">

# سياسة الأمان والتحقق القابل للتدقيق — `VÆLITH` (`فاليث` / `Moriyumi`)

> تلتزم هذه الوثيقة بمبدأ **الأمان القابل للتحقق بالأوامر**؛ لا نستخدم عبارات تسويقية غير قابلة للقياس، وكل ادعاء أمني أدناه مقرون بأمر مباشر يمكنك تشغيله بنفسك للتحقق من صحته.

---

## 1. نموذج التهديدات ونطاق الحماية
- **نموذج التهديدات الكامل:** [`docs/security/THREAT_MODEL.md`](docs/security/THREAT_MODEL.md)
- **خطة التحصين ومذكرة تشفير كامل الخزنة:** [`docs/security/PROTECTION_PLAN.md`](docs/security/PROTECTION_PLAN.md)

### ما نحمي منه فعلياً (Android)
1. **عدم وجود إذن `INTERNET`:** يعمل التطبيق محلياً بالكامل؛ تُرفض أي نسخة `release` في `CI` تلقائياً إذا تسلّل `android.permission.INTERNET` إلى المانيفست المدمج.
2. **قفل التطبيق (`App Lock`):**
   - عدم تركيب أو عرض أي محتوى قبل تحميل حالة القفل والمصادقة.
   - قفل فوري عند إطفاء الشاشة (`ACTION_SCREEN_OFF`)، والانتقال للخلفية (عند المهلة الفورية `0`) أو انتهاء المهلة.
   - إخفاء معاينة التطبيق في قائمة التطبيقات الأخيرة على `Android 13+` (`API 33+`) عبر `setRecentsScreenshotEnabled(false)` عند تفعيل القفل — **دون استخدام `FLAG_SECURE`** (تبقى لقطات الشاشة مسموحة للمستخدم).
   - تأخير متصاعد محفوظ بعد المحاولات الفاشلة (`30s → 900s`) محمي بمرجع رتيب (`elapsedRealtime`) ضد التلاعب بساعة الجهاز.
   - حجب عناوين ومحتوى الملاحظات في الويدجت (`Sticky`, `Quick`, `Tree`, `Planet`) والإشعارات (`NoteReminderReceiver`, التثبيت في شريط الإشعارات) عند تفعيل القفل العام أو للملاحظات السرية.
3. **الملاحظات السرية (`SEC-03`):** تشفير فعلي على القرص بـ `AES-256-GCM` باستخدام مفتاح بيانات `DEK` مغلَّف بمفتاح جذر داخل `AndroidKeyStore` مقترن بعامل `PIN` (و`Biometric CryptoObject`).
4. **النسخ الاحتياطية المشفرة (`MYV3` / `MYV2`):** تشفير موثّق `AES-256-GCM` مع ربط الترويسة (`AAD`) واشتقاق `PBKDF2-HMAC-SHA256` (`600,000` دورة في `MYV3` مع دعم قراءة `MYV2` القديمة) وفحص صارم لطول الملح والـ `IV` والنص المشفر ونطاق الدورات (`100k–2M`).
5. **عزل المكونات والملفات والمدخلات العدائية:**
   - `android:allowBackup="false"` مع استثناء كامل في `data_extraction_rules.xml` و`backup_rules.xml` و`android:usesCleartextTraffic="false"`.
   - `android:exported` صريح على كل مكوّن و`FLAG_IMMUTABLE` في كل `PendingIntent`.
   - التحقق من مدخلات `ACTION_SEND` و`EXTRA_OPEN_NOTE_ID` (حدود الحجم، رفض `file://` و`URI` التطبيق نفسه، فحص `MIME` الفعلي).
   - حصر `FileProvider` في `cacheDir/exports/` فقط مع فحص المسار القانوني وتنظيف الملفات المؤقتة عند الإقلاع.
   - حدود وحواجز ضد الملفات العدائية: `DOCX` (فشل آمن لـ `XXE`، `Zip-Slip`، حد المدخلات والحجم المضغوط والمفكوك)، `PDF` (دفق محدود `50 MB` وترويسة `%PDF-` وحد صفحات/أحرف)، الصور (فحص `magic bytes` و`inJustDecodeBounds` ضد قنابل البكسل)، و`SAF Markdown` (رفض اجتياز المسار والروابط الرمزية والملفات الثنائية والضخمة).
   - وسم مفتاح الاسترداد بـ `ClipDescription.EXTRA_IS_SENSITIVE` عند نسخه للحافظة؛ لا مسح تلقائي لنسخ النصوص العادية.
   - تجريد `Log.v/d/i` في نسخ `release`/`benchmark` عبر `R8` (`-assumenosideeffects`)؛ ولا توجد أي مكتبات تحليلات أو تتبع أعطال.
6. **سلسلة البناء والتوريد (`SEC-04`):** فشل فوري لبناء `release` دون مفاتيح الإنتاج (`-PallowUnsignedReleaseCi=true` حصراً للتحقق المحلي/PR)، تثبيت جميع `GitHub Actions` ببصمات `commit SHA`، فحص بصمة الشهادة، وإصدار ملف `SHA256SUMS.txt`.

### ما يقع خارج النطاق صراحةً
لا يدّعي التطبيق الحماية ضد: جهاز مكسور الحماية (`Rooted`) أو نظام تشغيل مخترق، برمجيات خبيثة تعمل أثناء فتح القفل، لقطات/تسجيل الشاشة، أو لوحة مفاتيح خبيثة. ولا يضيف التطبيق كشف روت أو `Anti-Debugging` أو `Play Integrity`.

### ملاحظة `Android Lint` حول `org.bouncycastle`
يُبلغ فحص `Android Lint` عن 3 تحذيرات `TrustAllX509TrustManager` مصدرها حزمة `org.bouncycastle:bcpkix-jdk15to18:1.72` التابعة لمكتبة `pdfbox-android` (لا من شيفرة التطبيق). هذه المسارات غير قابلة للوصول شبكياً لعدم وجود إذن `INTERNET` وتُجرَّد غير المستخدمة منها عبر `R8`.

---

## 2. أوامر التحقق القابلة لإعادة التشغيل (`PowerShell`)

| الادعاء الأمني | أمر التحقق المباشر |
| :--- | :--- |
| **تشغيل الحزمة الأمنية الكاملة (اختبارات + `Lint` + مانيفست + مصدّرات + أسرار)** | `powershell -ExecutionPolicy Bypass -File .\scripts\security\run_security_suite.ps1` |
| **اختبارات قفل التطبيق وعدم وجود `FLAG_SECURE` وتعتيم الويدجت/الإشعارات** | `.\gradlew.bat :app:testDebugUnitTest --tests "com.moryjin.moriyumi.Stage3pAppLockHardeningTest"` |
| **اختبارات المانيفست و`PendingIntent` و`ACTION_SEND` وحصر `FileProvider`** | `.\gradlew.bat :app:testDebugUnitTest --tests "com.moryjin.moriyumi.Stage3pManifestIntentFileProviderTest"` |
| **اختبارات العينات العدائية (`DOCX` / `PDF` / الصور / `MYV2-MYV3` / `SAF`)** | `.\gradlew.bat :app:testDebugUnitTest --tests "com.moryjin.moriyumi.Stage3pHostileInputFixturesTest"` |
| **اختبارات نظافة الملفات المؤقتة والحافظة وتجريد السجلات وشرح `RECORD_AUDIO`** | `.\gradlew.bat :app:testDebugUnitTest --tests "com.moryjin.moriyumi.Stage3pHygieneLoggingPermissionsTest"` |
| **اختبارات تثبيت `GitHub Actions` بـ `SHA` وبوابات `CI`** | `.\gradlew.bat :app:testDebugUnitTest --tests "com.moryjin.moriyumi.Stage3pSupplyChainGuardTest"` |
| **التحقق من غياب `INTERNET` ومطابقة أذونات المانيفست المدمج** | `powershell -ExecutionPolicy Bypass -File .\scripts\security\dump_and_diff_manifest.ps1` |
| **التحقق من المكونات المصدّرة مقابل قائمة السماح** | `powershell -ExecutionPolicy Bypass -File .\scripts\security\check_exported_components.ps1` |
| **فحص المستودع وتاريخ Git من الأسرار والمفاتيح والمسارات المحلية** | `powershell -ExecutionPolicy Bypass -File .\scripts\security\scan_repo_secrets.ps1` |
| **اختبار تشويش الـ `Intents` و`Monkey` (على المحاكي فقط!)** | `powershell -ExecutionPolicy Bypass -File .\scripts\security\fuzz_intents_emulator.ps1 -Serial emulator-5554` |
| **فحص بايتات القرص (`DB/WAL/cache/files`) على حزمة `.debug`** | `powershell -ExecutionPolicy Bypass -File .\scripts\security\scan_bench_disk_bytes.ps1 -Serial <SERIAL> -PackageName com.moryjin.moriyumi.debug` |

---

## 3. الإبلاغ عن الثغرات الأمنية
إذا اكتشفتَ ثغرة أمنية، يُرجى فتح تقرير خاص عبر `GitHub Security Advisories` في المستودع بدلاً من نشر تفاصيل الاستغلال في تذكرة عامة.

</div>
