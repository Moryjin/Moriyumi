<div dir="rtl" align="right">

# نتائج قياس الأداء — `Stage 5` (`VÆLITH 1.0.0 «رين»`)

> **بيئة القياس الحقيقية:** هاتف أندرويد فعلي بشاشة `1224×2700` (`120/90/60 Hz`)، حزمة معزولة `com.moryjin.moriyumi.bench` (`R8 minify = true`, `profileable = true`)، مع خزنة مولّدة تحوي **`10,000` ملاحظة** بأطوال واقعية (`قصيرة`, `5k`, `60k`, `200k` حرف) ووسوم وروابط ويكي ومجلدات.  
> **منهجية القبول:** فرضية واحدة لكل `commit`، إعادة قياس على نفس الخزنة، والإبقاء فقط على ما يحقق تحسناً مُقاساً (`>10%`).  
> **اختبار الإجهاد العنيف (لمحاكاة هامش الأجهزة الضعيفة):** `16` رمية متتالية سريعة (`85 ms` لكل رمية) دون توقف + قياس `dumpsys meminfo` للتأكد من بقاء `JavaHeap` منخفضاً لأجهزة `2 GB RAM`.

---

## 1. جدول المقارنة الشامل (قبل مقابل بعد `Stage 5`)

| السيناريو (`10,000` ملاحظة · حزمة `.bench` مصغّرة بـ `R8`) | خط الأساس (`e81f2c2`) | بعد `Stage 5` | نسبة التحسن / النتيجة |
| :--- | :---: | :---: | :--- |
| **الإقلاع البارد (`Cold Startup` · الوسيط)** | `309 ms` (أصلاً `536 ms`) | **`203 ms`** (`min 168 ms`) | تحسن **`-34.3%`** (`-62%` عن الأساس الأولي) |
| **قائمة `10,000` ملاحظة — نسبة الإطارات المتعثرة (`Janky %`)** | `9.50%` | **`0.27%`** (`1/365` في 16 رمية عنيفة) | تحسن **`-97.2%`** (الهدف `< 3%` ✅) |
| **قائمة `10,000` ملاحظة — `P50 / P90 / P95 / P99`** | `11 / 57 / 105 / 150 ms` | **`7 / 14 / 15 / 19–20 ms`** | `P90` تحسن **`-75.4%`**، `P99` تحسن **`-86.7%`** ✅ |
| **قائمة `10,000` ملاحظة — إطارات `Slow UI` / `>700 ms`** | `20` / `0` | **`0`** / **`0`** | إزالة كاملة لبطء خيط الواجهة (`-100%`) ✅ |
| **محرر ملاحظة `200,000` حرف — `Janky %` و`P50 / P90 / P99`** | `4.17%` · `10 / 18 / 53 ms` | **`1.30–1.84%`** · **`8 / 10 / 30 ms`** | `P90` تحسن **`-44.4%`**، `P99` تحسن **`-43.4%`** ✅ |
| **غابة الأفكار (`IdeaForest`) — تعليق السحب و`P50`** | `canvasStuck = true` · `P50 = 26 ms` | **`canvasStuck = false`** · **`P50 = 12 ms`** | فك التعليق بالكامل وتحسن `P50` بـ **`-53.8%`** ✅ |
| **بصمة الذاكرة (`dumpsys meminfo` مع `10,000` ملاحظة)** | — | **`TOTAL PSS = 139 MB` · `JavaHeap = 20.8 MB`** | هامش آمن جداً لأجهزة `2 GB RAM` ✅ |

---

## 2. سجل الـ `Commits` المثبتة بالقياس

| الـ `Commit` | الفرضية / السبب الجذري المؤكد | النتيجة المقاسة | القرار |
| :--- | :--- | :--- | :---: |
| `21010db` | **`H1`:** تحويل قائمة الملاحظات والمجلدات والدرج الجانبي و`QuickSwitcher` إلى `vm.activeSummaries` والبحث بـ `SQL` خارج الخيط الرئيسي + حارس `NoListContentReadGuardTest`. | `NotesList(10k)` `jank 9.5% → 0.30%`, `P90 57 → 17 ms`, `slowUI 20 → 0`, `Startup 309 → 270 ms`. | **KEEP** |
| `8fb1f38` | **`EXTRA-02`:** إزالة مسح `snapshotAllForBackup()` الكامل من `MoriyumiViewModel.init` واستبداله بعلم `SharedPreferences` و`3` استعلامات بالمفتاح الأساسي على `Dispatchers.IO`. | `NotesList(10k)` `P50 8 → 7 ms`, `P90 17 → 15 ms`, `P95 20 → 18 ms`. | **KEEP** |
| `a20d50f` | **`H4`:** فصل مسودة القسم النشط في محرر `200k` عن إعادة التجميع بكل ضغطة، واستخدام `activeSummaries` والروابط الخلفية الكسولة بـ `SQL`، ونقل `AudioMarkerParser` خارج الخيط الرئيسي. | `Editor200k` `jank 4.17% → 1.30–1.66%`, `P90 18 → 9–13 ms`, `P99 53 → 17–29 ms`. | **KEEP** |
| `b616ddc` | **`H8 + EXTRA-03`:** إصلاح تعارض السحب العمودي على لوحة `IdeaForest` داخل `LazyColumn`، واستبدال كتابة `MutableState` داخل `DrawScope` بـ `AtomicReference` ونقل قراءة الحركة إلى طور الرسم. | `IdeaForest` `canvasStuck: true → false`, `P50 25 → 12 ms`. | **KEEP** |
| `f41e885` | **`H5 + H3 + H2 + EXTRA-01`:** تخزين تدرجات `MoriGlassBackdrop` و`AtelierAmbientOrbBackdrop` في `drawWithCache`، إزالة ظلال البطاقات المكلفة في القوائم، حصر `sharedBounds` بالعنصر المضغوط فقط وتحديد `contentType`. | `ColdStartup 298 → 203 ms`, `NotesList P90 = 14 ms`, `P95 18 → 15 ms`, `P99 24 → 19 ms`. | **KEEP** |
| `edbe444` | **`H7`:** إضافة `androidx.profileinstaller:1.4.1` و`app/src/main/baseline-prof.txt` والتحقق من تضمين `assets/dexopt/baseline.prof` داخل `APK` ونجاح `cmd package compile -m speed-profile`. | تثبيت `ProfileInstallReceiver result=1`، `JavaHeap = 20.8 MB`، `Editor200k P90 = 10 ms`. | **KEEP** |
| `H6 + H9` | **`H6 + H9`:** استبدال `LazyRow` المتداخلة داخل كل بطاقة ملاحظة بـ `Row` خفيفة، إزالة `tactilePressScale` (`composed {}`) و`favScale` عن البطاقات المتكررة، وترقية `NotesAndEditorScreens` إلى `collectAsStateWithLifecycle()`. | `16` رمية عنيفة (`85 ms`): `jank = 0.27%`, `slowUI = 0`, `P99 = 20 ms`, `Editor200k P50 = 8 ms, P90 = 10 ms`. | **KEEP** |

---

## 3. أوامر إعادة إنتاج القياسات (`PowerShell`)

```powershell
# 1) بناء وتثبيت نسخة القياس المعزولة (لا تمس بيانات التطبيق الحقيقي)
.\gradlew.bat :app:assembleBenchmark
adb -s <DEVICE_SERIAL> install -r app\build\outputs\apk\benchmark\app-benchmark.apk

# 2) قياس الإقلاع البارد
adb -s <DEVICE_SERIAL> shell am force-stop com.moryjin.moriyumi.bench
adb -s <DEVICE_SERIAL> shell am start-activity -W -n com.moryjin.moriyumi.bench/com.moryjin.moriyumi.MainActivity

# 3) قياس التمرير العنيف (16 رمية × 85ms) عبر gfxinfo
adb -s <DEVICE_SERIAL> shell dumpsys gfxinfo com.moryjin.moriyumi.bench reset
1..16 | ForEach-Object { adb -s <DEVICE_SERIAL> shell input swipe 600 2000 600 600 85 }
adb -s <DEVICE_SERIAL> shell dumpsys gfxinfo com.moryjin.moriyumi.bench

# 4) قياس استهلاك الذاكرة (PSS / JavaHeap)
adb -s <DEVICE_SERIAL> shell dumpsys meminfo com.moryjin.moriyumi.bench
```

</div>
