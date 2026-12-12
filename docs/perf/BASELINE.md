<div dir="rtl" align="right">

# خط أساس الأداء الحقيقي — `Moriyumi / VÆLITH` (`Stage 1` / `Phase 0`)

> **تاريخ القياس:** `2026-12-12` · **المرجع:** فرع `main` (`bfb5d41` + حزمة `benchmark` المعزولة)
> **البيئة الفعلية للقياس:**
> - **الهاتف الحقيقي:** `HONOR 200 Pro` (`ELP-NX9`) · `Android 17 (API 37)` · `arm64-v8a` · شاشة `1224×2700` (`520 dpi`)
> - **معدل التحديث:** ديناميكي `120 / 90 / 60 Hz` (ميزانية الإطار `8.33 ms` على `120 Hz` و`16.67 ms` على `60 Hz`؛ أظهر `Perfetto` عمل `SurfaceFlinger` على `60 Hz` أثناء الحمل الثقيل).
> - **نسخة القياس:** نوع البناء المعزول `benchmark` (`com.moryjin.moriyumi.bench`، `initWith(release)`، `R8 minify = true`، `profileable = true`، توقيع `debug`، تخزين منفصل تماماً عن بيانات المستخدم).
> - **تأكيد العزل:** `aapt2 dump xmltree` أثبت `0` مراجع لـ `BenchmarkVaultSeeder` أو `profileable` داخل `app-release.apk`.

---

## 1. قياس الإقلاع البارد (`Cold Startup` — `5` محاولات لكل حجم)

أُجري القياس بـ `am force-stop` ثم `am start -W` على `com.moryjin.moriyumi.bench` (بلا `Baseline Profile` حالياً):

| حجم الخزنة | القراءات الخمس (`ms`) | الأدنى (`Min`) | الوسيط (`Median`) | الأقصى (`Max`) |
| :-- | :-- | --: | --: | --: |
| `100` ملاحظة | `277, 400, 345, 407, 415` | `277 ms` | **`400 ms`** | `415 ms` |
| `1,000` ملاحظة | `285, 571, 460, 398, 375` | `285 ms` | **`398 ms`** | `571 ms` |
| `10,000` ملاحظة | `555, 536, 655, 522, 487` | `487 ms` | **`536 ms`** | **`655 ms`** |

> **ملاحظة صادقة حول `Macrobenchmark` (`:benchmark:connectedBenchmarkAndroidTest`):**
> أُضيفت وحدة `:benchmark` كاملةً (`StartupTimingMetric` + `FrameTimingMetric`)، لكن تشغيلها المباشر على الهاتف فشل في خطوة `DROP_SHADER_CACHE` لأن التطبيق لا يعتمد بعد صراحةً على `androidx.profileinstaller:1.4.1` (`ProfileInstallReceiver` أعاد `result=0` بدل `14`). ستُضاف `profileinstaller:1.4.1` في خطوة تفعيل `Baseline Profile` (`H7`) لإعادة تشغيل اختبارات `Macrobenchmark` مباشرةً وبمقارنة قبل/بعد.

---

## 2. جدول القياس الشامل (`الشاشة × حجم الخزنة × مقاييس gfxinfo`)

مقاييس `adb shell dumpsys gfxinfo com.moryjin.moriyumi.bench` بعد التصفير (`reset`) وحلقة سحب مبرمجة موحّدة (`scripts/perf/measure_baseline.ps1` و`measure_missing4.ps1`):

| الشاشة | حجم الخزنة | الإطارات | الإطارات الثقيلة (`Janky %`) | `P50` (`ms`) | `P90` (`ms`) | `P95` (`ms`) | `P99` (`ms`) | `Slow UI` | `Slow Draw` | إطارات `> 700ms` | ملاحظات ميدانية |
| :-- | --: | --: | --: | --: | --: | --: | --: | --: | --: | --: | :-- |
| **Notes List** | `100` | `349` | `1.43%` | `14` | `25` | `30` | `34` | `5` | `0` | `0` | يتجاوز `16ms` عند `P90` |
| **Notes List** | `1,000` | `303` | **`6.93%`** | `20` | **`40`** | **`93`** | **`150`** | **`21`** | **`12`** | **`2`** | فشل كامل لمعيار القبول (`<3%` و`0 >700ms`) |
| **Notes List** | `10,000` | `288` | **`6.25%`** (`8.93%` إعادة) | `19` | **`36–40`** | **`81–105`** | **`150`** | **`18–23`** | **`13–19`** | **`1`** | تقطّع واضح أثناء السحب السريع |
| **Kanban** | `100` | `347` | `0.86%` | `26` | `30` | `31` | `38` | `0` | `3` | `0` | زمن إطار مرتفع (`P50=26ms`) |
| **Kanban** | `1,000` | `344` | `0.58%` | `20` | `23` | `24` | `34` | `2` | `1` | `0` | يتجاوز `16ms` في كل الإطارات تقريباً |
| **Kanban** | `10,000` | `348` | `0.29%` | `21` | `27` | `28` | `32` | `0` | `1` | `0` | زمن إطار مرتفع مستمر |
| **Folders** | `100` | `552` | `0.54%` | `7` | `10` | `12` | `21` | `1` | `3` | `0` | سلس على `100` ملاحظة |
| **Folders** | `1,000` | `284` | `2.11%` | `11` | `14` | `18` | `23` | `2` | `4` | `0` | يبدأ التباطؤ |
| **Folders** | `10,000` | `394` | `0.51%` | **`22`** | **`24`** | `25` | `31` | `1` | `2` | `0` | تضاعف `P50` (`3×`) بسبب `activeNotes` داخل `items(folders)` |
| **Calendar** | `100` | `360` | `0.00%` | `15` | `18` | `20` | `23` | `0` | `0` | `0` | قريب من `60 Hz`، فوق حد `120 Hz` |
| **Calendar** | `1,000` | `354` | `0.00%` | `16` | `18` | `20` | `22` | `0` | `0` | `0` | ثابت نسبياً |
| **Calendar** | `10,000` | `352` | `0.00%` | `15` | `18` | `19` | `22` | `0` | `0` | `0` | ثابت نسبياً |
| **Idea Forest** | `100` | `354` | `0.00%` | **`30`** | **`32`** | `32` | `36` | `0` | `0` | `0` | **`canvasStuck = True`** (تأكيد `H8`!) |
| **Idea Forest** | `1,000` | `354` | `0.00%` | **`26`** | **`28`** | `29` | `31` | `0` | `0` | `0` | **`canvasStuck = True`** (تأكيد `H8`!) |
| **Idea Forest** | `10,000` | `356` | `0.00%` | **`26`** | **`28`** | `29` | `31` | `0` | `0` | `0` | **`canvasStuck = True`** — السحب من فوق اللوحة لا يمرّر الصفحة |
| **Solar System (3D)** | `100` | `358` | `0.28%` | `18` | `21` | `22` | `25` | `0` | `1` | `0` | إعادة تركيب 60fps عبر `simElapsedSec` |
| **Solar System (3D)** | `1,000` | `349` | `1.15%` | `18` | `21` | `23` | `24` | `3` | `4` | `0` | `pointerInput` يُعاد تشغيله كل `16ms` |
| **Solar System (3D)** | `10,000` | `356` | `0.00%` | `19` | `22` | `22` | `24` | `0` | `0` | `0` | يتجاوز `16ms` في `P50` |
| **Knowledge Graph (2D)** | `100` | `68` | **`100.00%`** | **`200`** | **`350`** | **`350`** | **`550`** | **`54`** | **`68`** | **`24`** | أسوأ شاشة على الإطلاق حتى على `100` ملاحظة! |
| **Knowledge Graph (2D)** | `1,000` | `57` | **`17.54%`** | `8` | **`1,100`** | **`1,850`** | **`4,050`** | `9` | `10` | **`18`** | تجمّد `4` ثوانٍ في الإطار الواحد! |
| **Knowledge Graph (2D)** | `10,000` | **`0`** | **تجمّد كامل** | — | — | — | — | — | — | **ANR** | **تجمّد تام للواجهة (`0` إطارات)** بسبب فيزياء `O(N²)` ومسح Regex على الخيط الرئيسي |
| **Settings** | `100` | `276` | `2.54%` | **`9`** | **`12`** | `14` | `28` | `2` | `6` | `0` | أسرع شاشة (لا تحوي `AtelierAmbientOrbBackdrop`!) |
| **Settings** | `1,000` | `279` | `2.51%` | `10` | `13` | `17` | `26` | `1` | `7` | `0` | مستقرة |
| **Settings** | `10,000` | `276` | `2.90%` | `9` | `12` | `17` | `24` | `2` | `7` | `0` | مستقرة (`P50=9ms` دليل مباشر على أثر الخلفية المتحركة في الشاشات الأخرى!) |
| **Flashcards** | `100` | `355` | `0.00%` | `8` | `9` | `10` | `12` | `0` | `0` | `0` | سلسة |
| **Flashcards** | `10,000` | `17` | `5.88%` | `5` | `101` | `117` | `117` | `1` | `1` | `0` | شاشة بطاقة ثابتة (بلا قائمة تمرير طويلة)؛ `1` إطار بطيء عند التبديل |
| **Editor (`200k` حرف)** | `100` | `225` | **`3.11%`** | `15` | `20` | `21` | **`61`** | `3` | `6` | `0` | تجاوز `16ms` في التمرير والكتابة |
| **Editor (`200k` حرف)** | `1,000` | `230` | **`3.48%`** | `14` | `17` | `20` | `25` | `2` | `6` | `0` | تجاوز حد `3%` |
| **Editor (`200k` حرف)** | `10,000` | `222` | **`3.60%`** | `12` | `18` | `20` | **`61`** | `3` | `6` | `0` | شوكة `Compose:recompose` بلغت `3,257ms` في `Perfetto`! |
| **PDF Viewer (`12` صفحة)** | `100 / 1k / 10k` | `0` | `N/A` | — | — | — | — | `0` | `0` | `0` | `PdfViewerDialogScreen` يعرض صفحة واحدة مع أزرار تقليب (لا تمرير عمودي مستمر باللمس) |

---

## 3. أدلة `Perfetto` لأسوأ 3 شاشات (شرائح الخيط الرئيسي و`RenderThread`)

التُقطت `3` ملفات `Perfetto v54.0` حقيقية على `HONOR 200 Pro` (`6` ثوانٍ لكل شاشة) وحُلّلت شرائح `VRI[MainActivity]` والخيط الرئيسي و`RenderThread` وخيط `JIT`:

### أ) `Knowledge Graph (2D)` (`1,000` ملاحظة — `17.16 MB` trace)
- **الخيط الرئيسي (`TID 11606`):**
  - `Choreographer#doFrame`: إجمالي `17,021.9 ms`، **أقصى إطار = `3,037.23 ms`**، المتوسط `50.66 ms` (`n = 336`).
  - `Recomposer:recompose` (`n = 352` خلال 6 ثوانٍ ≈ `59` إعادة تركيب/ثانية!) · `Compose:recompose` (`n = 403`) · `Compose:applyChanges` (**أقصى = `127.67 ms`**).
- **خيط الرسم `RenderThread` (`TID 11629`):**
  - `DrawFrames`: **أقصى = `3,293.55 ms`** · `waitForBufferRelease`: `11,143.3 ms` (`max = 3,283.04 ms`).
  - تشبّع GPU كامل: **`19,616` عملية `CircleOp`** + **`17,007` `FillRectOp`** + **`9,692` `AtlasTextOp`** + **`9,658` `FillRRectOp`** + **`1,249` `AAFlatteningConvexPathOp` (`598.6 ms`)** خلال `6` ثوانٍ فقط!
- **خيط `JIT` (`TID 11610`):** تجميع `Compiling baseline` (`n = 222`، شوكة واحدة بلغت **`3,651.75 ms`**).

### ب) `Notes List` (`10,000` ملاحظة — `3.28 MB` trace)
- **الخيط الرئيسي (`TID 10946`):**
  - `Compose:recompose`: إجمالي `357.1 ms`، **أقصى شوكة = `175.12 ms`** (`n = 120`).
  - `dispatchInputEvent MotionEvent ACTION_DOWN` / `deliverInputEvent`: **أقصى تأخير لمس = `519.25 ms`**!
  - `Record View#draw()`: إجمالي `271.4 ms`، **أقصى = `60.53 ms`**، متوسط `12.92 ms`.
  - `AndroidOwner:measureAndLayout`: إجمالي `118.4 ms`، **أقصى = `39.69 ms`**.
- **خيط الرسم `RenderThread` (`TID 10967`):**
  - `shader_compile` + `cache miss` + `driver_link_program`: **`340.2 ms` (`max = 90.01 ms`، `n = 17`)**.
  - `flush layers`: **`200.9 ms` (`max = 97.95 ms`)** — أثر مباشر للظلال وطبقات الـ offscreen (`Modifier.shadow` و`graphicsLayer`).
  - `CircleOp` (`137.9 ms`، `max = 90.07 ms`) + `CircularRRectOp` (`102.1 ms`، `n = 719`) + `FillRectOp` (`79.5 ms`، `n = 841`) — أثر `AtelierAmbientOrbBackdrop` والخلفيات المتكدّسة.
- **خيط `JIT` (`TID 10950`):** `Compiling baseline`: `224.9 ms` (`n = 129`، `max = 137.86 ms`).

### ج) `Editor (200k chars)` (`10,000` ملاحظة — `9.66 MB` trace)
- **الخيط الرئيسي (`TID 10946`):**
  - `Choreographer#doFrame`: **أقصى إطار = `5,504.22 ms`**، متوسط `77.65 ms`.
  - `Recomposer:recompose` / `Compose:recompose`: إجمالي `3,302.7 ms`، **أقصى شوكة = `3,257.33 ms`** (تجمّد `3.26` ثانية في إعادة تركيب واحدة أثناء فتح/كتابة مستند `200k` حرف!).
  - `AndroidOwner:measureAndLayout`: **أقصى = `116.17 ms`** · `Record View#draw()`: **أقصى = `116.26 ms`**.
- **خيط `JIT` (`TID 10950`):** `Compiling baseline` `5,560.4 ms` (`ScopedCodeCacheWrite` `4,844.3 ms`).

---

## 4. ترتيب الأسباب الحقيقية المؤكّدة بالأدلة (تمهيداً لخطة الإصلاح `Phase 1`)

| الترتيب | السبب الجذري | الفرضية المرتبطة | الدليل المقاس من `gfxinfo` / `Perfetto` والكود |
| --: | :-- | :-- | :-- |
| **1** | **فيزياء `Knowledge Graph` (`O(N²)`) + إعادة تركيب 60fps + `19k+` عملية رسم `CircleOp`** | `PERF-01` (سبب إضافي كشفه القياس!) | تجمّد تام (`0` إطارات) عند `10k`؛ `P99=4,050ms` عند `1k`؛ `100%` jank عند `100`؛ `Perfetto`: `Recomposer:recompose n=352` و`CircleOp n=19,616` |
| **2** | **قائمة الملاحظات + `10` شاشات تجمع `activeNotes` الكاملة (`SELECT *`) + مسح Regex/WikiLinks/WordCount على الخيط الرئيسي + `ObsidianVaultDrawer` الدائم** | **`H1`** (مؤكّدة!) | `Notes List (1k/10k)`: `jank=6.25–8.93%`، `P90=36–40ms`، `P99=150ms`، `1–2` إطار `>700ms`؛ `Folders`: تضاعف `P50` من `7ms` إلى `22ms`؛ `Perfetto`: `Compose:recompose max=175.1ms` و`ACTION_DOWN stall=519.2ms` |
| **3** | **المحرر: `BasicTextField` واحد لـ `200k` حرف داخل `verticalScroll` + إعادة `join`/`splitIntoSections` و`AudioMarkerParser` على الخيط الرئيسي مع كل ضغطة حرف** | **`H4`** (مؤكّدة!) | `Editor (200k)`: `jank=3.11–3.60%`، `P99=61ms`؛ `Perfetto`: `Compose:recompose max=3,257ms` و`measureAndLayout max=116.2ms` |
| **4** | **تكديس الخلفيات (`3` خلفيات في `NotesStudioScreen`) وقراءة حركة `AtelierAmbientOrbBackdrop` في التركيب + `Modifier.shadow(10.dp)` على كل بطاقة في القوائم** | **`H3` + `H5`** (مؤكّدتان!) | مقارنة مباشرة: `Settings` (بلا خلفية متحركة) حققت `P50=9ms / P90=12ms`، بينما الشاشات المزودة بالخلفية والظلال (`Kanban/Forest/Solar/Notes`) قفزت إلى `P50=19–30ms`؛ `Perfetto`: `flush layers 200.9ms (max 97.9ms)` و`CircleOp/CircularRRectOp` |
| **5** | **تضارب إيماءات اللوحات داخل التمرير (`IdeaForest` داخل `LazyColumn`) + تمرير قيم 60fps (`simElapsedSec`/`latestHits`) لمفاتيح `pointerInput`** | **`H8`** (مؤكّدة!) | **`canvasStuck = True`** على `Idea Forest` في كل الأحجام (`100`/`1k`/`10k`)؛ و`IdeaTreeVisualRenderers` + `SolarSystemAndEarthScreen` يلغيان السحب كل `16ms` |
| **6** | **غياب `Baseline Profile` + تجميع `JIT` كثيف أثناء التمرير والكتابة** | **`H7`** (مؤكّدة!) | `Perfetto` خيط `JIT`: `224.9ms` (`n=129`) في `Notes List`، و`5,560ms` في `Editor`، و`3,651ms` في `Knowledge Graph`؛ والإقلاع البارد `400–536ms` |
| **7** | **تكديس `sharedBounds` + `animateItem` + `StaggeredReveal` على كل صف، و`53` `collectAsState`، و`29` قائمة كسولة بلا `key`** | **`H2` + `H6` + `H9`** (مؤكّدة ساكنة، يُعزل أثر كل منها رقمياً في `Phase 2`) | `NotesAndEditorScreens.kt:779-792`؛ `53` `collectAsState()` مقابل `0` `collectAsStateWithLifecycle()`؛ `29` `items` بلا `key` |

---

## 5. أوامر إعادة إنتاج كل قياس بدقة

```powershell
# 1. بناء نسخة benchmark المعزولة وتثبيتها على الهاتف
.\gradlew.bat :app:assembleBenchmark
adb install -r app\build\outputs\apk\benchmark\app-benchmark.apk

# 2. قياس gfxinfo عبر الشاشات الـ 11 ولأحجام 100 / 1,000 / 10,000 ملاحظة
powershell -ExecutionPolicy Bypass -File scripts\perf\measure_baseline.ps1 -Device <SERIAL> -OutJson baseline_results.json
powershell -ExecutionPolicy Bypass -File scripts\perf\measure_missing4.ps1 -Device <SERIAL> -OutJson missing4_results.json

# 3. التقاط آثار Perfetto لأسوأ 3 شاشات وقياس الإقلاع البارد 5×
powershell -ExecutionPolicy Bypass -File scripts\perf\capture_traces_and_startup.ps1 -Device <SERIAL> -OutDir traces
```

---

## 6. قياس ما بعد حارس `PERF-05` لنسخة `RC1` (`Knowledge Graph 2D` على `10,000` ملاحظة)

| الشاشة (`10,000` ملاحظة · `benchmark`) | الإطارات المقاسة | Janky % | P50 | P90 | P95 | P99 | Slow UI | إطارات `>700ms` |
| :-- | --: | --: | --: | --: | --: | --: | --: | --: |
| قبل (`Baseline`) | `0` (تجمّد ANR) | `—` | `—` | `—` | `—` | `—` | `—` | تجمّد تام |
| بعد حارس `RC1` (`nodeCap=120` + «عرض المزيد» + `Dispatchers.Default` + توقف تلقائي عند السكون) | **`354`** | **`0.56%`** (`2/354`) | **`19ms`** | **`23ms`** | **`27ms`** | **`42ms`** | **`1`** | **`0`** |

</div>
