<div dir="rtl" align="right">

# خطة تحسين الأداء — المرحلة الأولى (`Phase 1` · `Stage 5 Architecture & Execution Plan`)

> **المشروع:** `Moriyumi / VÆLITH` · **المرجع القياسي:** `docs/perf/BASELINE.md` (قياسات حقيقية على `HONOR 200 Pro` · `Android 17 / API 37` · `1224×2700` · `120/90/60 Hz`)
> **الهدف الكمي النهائي (`Acceptance Criteria`):**
> - **إطارات التمرير والتحرير:** `Janky % < 3%` عبر كل الشاشات ولأحجام `100` / `1,000` / `10,000` ملاحظة، مع **`0` إطار `> 700 ms`**.
> - **ميزانية الإطار:** `P90 ≤ 16.67 ms` (`60 Hz`) في كل القوائم والمحرر، واستهداف `P50 ≤ 8.33 ms` (`120 Hz`) في القوائم السلسة (`Notes List`، `Folders`، `Kanban`).
> - **الإقلاع البارد (`Cold Startup`):** خفض الوسيط عند `10,000` ملاحظة من `536 ms` إلى **`≤ 320 ms`** (وبلا تحميل `SELECT *` كامل عند التشغيل).
> - **إزالة التجمّدات الكاملة (`ANR / Stuck Gestures`):** إنهاء تجمّد `Knowledge Graph (2D)` (`0` إطارات عند `10k`) وإنهاء `canvasStuck = True` في `Idea Forest`.
> - **الحفاظ على الهوية البصرية:** الإبقاء الكامل على لغة التصميم **`Mori Glass`** (الحواف الانكسارية المضيئة، الشفافية المتدرجة، والتدرج الزجاجي) دون التضحية بهويتها إلا عند ثبوت أثر مباشر في `RenderThread` مع بديل بصري مكافئ.

---

## 1. إعلان الملفات المشتركة وتنسيق الدمج بعد `Stage 3/4 RC1` (إلزامي)

### أ) جدول الملفات المشتركة (`Shared Files Declaration`)

تمسّ خطة المرحلة الخامسة (`Stage 5`) أربعة ملفات محورية مشتركة مع مسار `Stage 3/4 RC1`، إلى جانب ملفات مساعدة مرتبطة بها:

| الملف المشترك | الدور في `Stage 3/4 RC1` | الدور في `Stage 5` (الأداء) | نقطة التماس المحتملة |
| :-- | :-- | :-- | :-- |
| `core/database/.../MoriyumiDatabase.kt` (+ `MoriyumiStorage.kt`، `MoriyumiModels.kt`) | تنفيذ الترقية الموحّدة للمخطط `MIGRATION_6_7` (`v6 → v7`) وحراستها باختبار `MoriyumiMigrationContractTest` | استهلاك أعمدة الملخص المحسوبة مسبقاً والفهارس المعلنة داخل `observeActiveSummaries()` دون أي تعديل إضافي على رقم الإصدار | **تُحسم بالكامل داخل `RC1`** — صفر ترقيات مخطط في `Stage 5` |
| `app/src/main/kotlin/.../MoriyumiViewModel.kt` | تحديثات تدفقات البيانات والاستقرار والتهيئة الأولية في `init` | إزالة استدعاء `storage.snapshotAllForBackup()` من `init` (سطر `158`)، وتوفير `StateFlow<List<NoteSummary>>` وعمليات البحث عبر `SQL` (`searchActiveNoteIds`) بدل `activeNotes` الكاملة | تعديل `init` ودوال الحفظ (`saveNoteWithGamification`) لحساب حقول الملخص قبل `upsert` |
| `app/src/main/kotlin/.../ui/screens/NotesAndEditorScreens.kt` | استقرار شاشة القائمة والمحرر وحفظ الحالة | فصل `NotesStudioScreen` إلى `activeSummaries` (`H1`)، تقليص الخلفيات المكدّسة (`H3`)، تفكيك `StaggeredReveal` + `sharedBounds` (`H2`)، وإصلاح مسار المحرر `200k` (`H4`) | ملف ضخم (`3,638` سطراً) — يُعدّل عبر `commits` متسلسلة صغيرة بعد `RC1` فقط |
| `app/build.gradle.kts` (+ `gradle/libs.versions.toml`، `settings.gradle.kts`) | إعدادات البناء والتوقيع وتبعيات الإصدار | إضافة `androidx.profileinstaller:1.4.1` وتطبيق إضافة `androidx.baselineprofile` (`H7`) وتفعيل `:benchmark` بمسار `Baseline Profile` | إضافة تبعيات وإضافة Gradle واحدة معزولة في `commit` مخصص لـ `H7` |

### ب) بروتوكول التنسيق النظيف بعد هبوط `Stage 3/4 RC1`

1. **توحيد ترقية قاعدة البيانات (`v6 → v7`) داخل `RC1` — صفر ترقيات إضافية في `Stage 5`:**
   - قاعدة البيانات حالياً عند `version = 6` (`MoriyumiDatabase.kt:377`)، وقد حُذفت الفهارس القديمة في `MIGRATION_5_6` (الأسطر `466-471`) لأنها لم تكن معلنة في `@Entity(indices)`.
   - تُدمج متطلبات `H1` مباشرةً ضمن ترقية **`MIGRATION_6_7` الموحّدة في `RC1`**:
     - **أعمدة ملخص محسوبة عند الكتابة على جدول `notes`:** `cachedExcerpt TEXT NOT NULL DEFAULT ''`، `cachedWikiLinksCount INTEGER NOT NULL DEFAULT 0`، `cachedInlineTagsJson TEXT NOT NULL DEFAULT '[]'`، `cachedChecklistDone INTEGER NOT NULL DEFAULT 0`، `cachedChecklistTotal INTEGER NOT NULL DEFAULT 0`.
     - **فهارس معلنة رسمياً داخل `@Entity(tableName = "notes", indices = [...])` ومنشأة في `MIGRATION_6_7`:**
       - `idx_notes_active_sort (isTrashed, isPinned, updatedAtMs)`
       - `idx_notes_folder (isTrashed, folderId)`
       - `idx_notes_tree (isTrashed, treeId)`
       - `idx_notes_calendar (isTrashed, calendarDateKey)`
       - `idx_notes_planet (isTrashed, planetId, moonId)`
       - `idx_notes_kanban (isTrashed, kanbanStatus)`
   - يتحقق اختبار `MoriyumiMigrationContractTest.kt` آلياً من تطابق كل عمود وفهرس بين `@Entity` و`MIGRATION_6_7` لمنع أي انهيار في `Room.onValidateSchema()`.
   - النتيجة: عند انطلاق `Stage 5` فوق `RC1`، يكون المخطط `v7` جاهزاً بالكامل، ولا يُسمح لأي `commit` في `Stage 5` برفع إصدار القاعدة إلى `v8`.
2. **التفرّع والتسلسل (`Branching & Sequencing`):**
   - تبدأ فروع تنفيذ `Stage 5` مباشرةً من آخر `commit` مستقر بعد دمج `RC1` في `main`.
   - تُقسّم التعديلات على الملفات المشتركة إلى `commits` ذرية (`Atomic Commits`): فرضية واحدة لكل `commit`، مع إعادة قياس `gfxinfo` / `Macrobenchmark` بعد كل `commit` قبل الانتقال للتالي.
   - في `NotesAndEditorScreens.kt` تُنفّذ التعديلات بترتيب غير متداخل: أولاً طبقة البيانات في `NotesStudioScreen` (`H1`)، ثم محرر النصوص `NoteEditorScreen` (`H4`)، ثم الخلفيات (`H3`)، ثم حركات البطاقات (`H2`)، ثم مفاتيح القوائم (`H9`).

---

## 2. جدول التحقق من الفرضيات (`H1` – `H9` + `PERF-05` + الأسباب المكتشفة من `Perfetto`)

### ملخص حالة الفرضيات والأسباب الجذرية

| المعرّف | السبب / الفرضية | الحالة (`Status`) | الأولوية |
| :-- | :-- | :-- | :-- |
| **`PERF-05`** | تجمّد `Knowledge Graph (2D)` (فيزياء `O(N²)` + Regex على الخيط الرئيسي + تشبّع GPU) | **`CONFIRMED`** (حرج / `ANR`) | `P0` |
| **`H1`** | جمع `activeNotes` (`SELECT *`) في `10` مواضع + Regex/WordCount في القوائم + `ObsidianVaultDrawer` الدائم | **`CONFIRMED`** | `P0` |
| **`EXTRA-02`** | تحميل كامل الخزنة `snapshotAllForBackup()` داخل `MoriyumiViewModel.init` عند كل إقلاع | **`CONFIRMED`** (كشفه التحليل + `Cold Startup`) | `P0` |
| **`H4`** | محرر `200k` حرف: `joinSections`/`splitIntoSections` و`AudioMarkerParser` على الخيط الرئيسي بكل ضغطة حرف + `BasicTextField` داخل `verticalScroll` | **`CONFIRMED`** | `P0` |
| **`H3`** | تكديس `3` خلفيات `Canvas` في `NotesStudioScreen` + قراءة حركة `AtelierAmbientOrbBackdrop` في التركيب + `AtelierDotBackdrop` (`~2,550` دائرة) | **`CONFIRMED`** | `P1` |
| **`EXTRA-01`** | ترجمة وتجميع مظلّلات GPU (`shader_compile` / `cache miss`) بسبب إنشاء `Brush.radialGradient` و`linearGradient` متغيرة في كل إطار | **`CONFIRMED`** (كشفه `Perfetto`) | `P1` |
| **`H5`** | `Modifier.shadow(10.dp)` + تخصيص `Brush` دون `remember` + `tactilePressScale` (`composed {}` + `graphicsLayer`) داخل `MoriGlassCard` لكل بطاقة | **`CONFIRMED`** | `P1` |
| **`H8`** | تضارب إيماءات `Idea Forest` (`canvasStuck = True`) + تمرير حالات `60fps` (`simElapsedSec`، `latestHits`) لمفاتيح `pointerInput` | **`CONFIRMED`** | `P1` |
| **`EXTRA-03`** | تعديل `Compose MutableState` داخل `DrawScope` (`latestProjected`، `canvasCenter`، `latestHits`، `canvasSize`) مما يُحدث حلقة رسم←إعادة تركيب | **`CONFIRMED`** (كشفه تدقيق الكود + `Perfetto`) | `P1` |
| **`H7`** | غياب `Baseline Profile` و`profileinstaller:1.4.1` + تجميع `JIT` كثيف أثناء التمرير والكتابة | **`CONFIRMED`** | `P1` |
| **`H2`** | تكديس `sharedBounds` + `animateItem` + `StaggeredReveal` (`LaunchedEffect` + `Animatable` + `graphicsLayer`) على كل صف | **`CONFIRMED`** (ساكنة؛ أثرها يُعزل بعد `H1`/`H3`/`H5`) | `P2` |
| **`H6`** | `53` استدعاء `collectAsState()` مقابل `0` لـ `collectAsStateWithLifecycle()` | **`PARTIALLY CONFIRMED`** (ساكنة `100%`؛ الأثر التشغيلي يظهر عند تعدد التبويبات والخلفية) | `P2` |
| **`H9`** | `36` موضع `items`/`itemsIndexed` بلا `key` (منها `29` في شاشات وقوائم فعلية، وغياب `contentType`) | **`PARTIALLY CONFIRMED`** (قائمة `Notes List` نفسها ممهورة بـ `key`، والأثر يتركز في `Reading Mode` و`Outline` و`Calendar` و`Heatmap`) | `P2` |

> **ملاحظة شفافة حول الشاشات المستثناة من فرضيات التمرير:**
> - **`PDF Viewer (`12` صفحة)`:** أظهر `0` إطارات تمرير في `BASELINE.md` لأن `PdfViewerDialogScreen` يعتمد تقليب صفحة بصفحة بالأزرار لا التمرير العمودي المستمر؛ لا توجد فرضية مرفوضة (`REJECTED`) تستدعي إصلاحاً فورياً له ما لم يُضف وضع تمرير مستمر مستقبلاً.
> - **`Flashcards`:** سلسة (`P50 = 8 ms`، `0%` jank عند `100`)، مع إطار انتقالي بطيء واحد (`101–117 ms`) عند `10,000` ملاحظة يعود جزئياً لضغط الذاكرة من `H1` وغياب `Baseline Profile` (`H7`).

---

### التفصيل الكامل لكل سبب (الأدلة، الإصلاح، المكسب المتوقع، المخاطر، وحراس عدم التراجع)

#### 1) `PERF-05` — تجمّد `Knowledge Graph (2D)` والكرة `3D` (`ANR` حرج)
- **الحالة:** **`CONFIRMED`** (أسوأ شاشة في التطبيق بالكامل).
- **الأدلة من `BASELINE.md` والكود:**
  - `gfxinfo`: عند `100` ملاحظة: **`100.00%` jank**، `P50 = 200 ms`، `P90 = 350 ms`، `P99 = 550 ms`، `24` إطاراً `> 700 ms`. عند `1,000` ملاحظة: `P90 = 1,100 ms`، `P95 = 1,850 ms`، **`P99 = 4,050 ms`**، `18` إطاراً `> 700 ms`. عند `10,000` ملاحظة: **`0` إطارات (`ANR` / تجمّد كامل)**.
  - `Perfetto` (`1k`): `Choreographer#doFrame` إجمالي `17,021.9 ms` (`max = 3,037.23 ms`)؛ `Recomposer:recompose n = 352` خلال `6` ثوانٍ (`≈ 59/s`)؛ `Compose:applyChanges max = 127.67 ms`؛ `RenderThread DrawFrames max = 3,293.55 ms` و`waitForBufferRelease = 11,143.3 ms`؛ تشبّع GPU بـ `19,616 CircleOp` + `17,007 FillRectOp` + `9,692 AtlasTextOp` + `1,249 AAFlatteningConvexPathOp (598.6 ms)`؛ `JIT` شوكة `3,651.75 ms`.
  - الكود: `KnowledgeGraphScreen.kt:147, 182-184` يجمع `activeNotes` ويشغّل `buildGraph()` (مع Regex على كل النصوص في `MoriyumiKnowledgeEngine.kt:542-561`) متزامناً على الخيط الرئيسي؛ و`KnowledgeGraphScreen.kt:827-863` يستدعي `GraphPhysicsSolver.step()` (`O(N²)` في `GraphPhysicsSolver.kt:65-83`) `28` مرة عند الفتح ثم مرة كل إطار مع `frameTick++`؛ و`KnowledgeGraphScreen.kt:979-1059` يرسم كل العقد والهالات والنصوص بلا `Viewport Culling` ولا سقف عقد.
- **اتجاه الإصلاح المحدد (`Minimal Diff`):**
  1. نقل `buildGraph()` وحساب الخطوات الأولية للفيزياء بالكامل إلى `Dispatchers.Default` عبر `LaunchedEffect` مع مؤشر تحميل لطيف، والاعتماد على جدول/ملخص الروابط الخفيف بدل مسح `content` كامل عند توفره.
  2. فرض سقف عرض ذكي (`MAX_RENDER_NODES = 250` مرتبة حسب درجة الاتصال + المثبّتة + المطابقة للبحث، مع زر "توسيع النطاق" أو تصفية تلقائية عند `N > 250`)، وإضافة شبكة مكانية (`Uniform Spatial Grid` أو `Barnes-Hut` مبسّط) في `GraphPhysicsSolver.kt` لكسر تعقيد `O(N²)` إلى `O(N)`، مع إنهاء المحاكاة (`sleep`) فور هبوط الطاقة أو تجاوز `120` خطوة.
  3. في `Canvas` (`InteractivePhysicsGraphCanvas` و`TacticalGlobeGraphCanvas`): تطبيق `Viewport Culling`، وتخفيض مستوى التفاصيل (`LOD`: إخفاء التسميات النصية والهالات الـ `radialGradient` عندما `zoom < 0.75f` أو `visibleNodes > 80`)، وعدم رسم `Brush.radialGradient` لكل عقدة بل للعقدة المحددة/المطابقة فقط.
  4. إزالة `frameTick++` المسبّب لـ `59` إعادة تركيب/ثانية وتمرير قراءة مصفوفة المواقع عبر حالة مُبطّأة أو `drawBehind` دون إعادة تركيب شجرة الشاشة العلوية.
- **المكسب المتوقع:**
  - عند `10,000` ملاحظة: من **`ANR` (`0` إطارات)** إلى استجابة فورية مع **`Janky % < 3%`** و`P90 ≤ 16.67 ms` و**`0` إطارات `> 700 ms`**.
  - عند `100` و`1,000` ملاحظة: خفض `P99` من `550–4,050 ms` إلى **`≤ 20 ms`** وخفض `CircleOp` بنسبة `> 90%`.
- **المخاطر والتخفيف:**
  - *خطر:* شعور المستخدم باختفاء بعض العقد في الخزنات الضخمة (`10k`).
  - *تخفيف:* عرض شارة واضحة في الشريط العلوي (`عرض أهم 250 عقدة من أصل 10,000 — ابحث لإظهار أي عقدة`)، مع ضمان ظهور كل عقدة مطابقة لـ `searchQuery` فوراً.
- **التحقق وحارس عدم التراجع:**
  - اختبار وحدة `GraphPhysicsSolverTest`: قياس زمن `step()` على `250` عقدة `< 2 ms`، والتحقق من ثبات سقف `buildGraph` عند `10,000` ملاحظة.
  - اختبار `Macrobenchmark` لشاشة `KnowledgeGraph (10k)`: شرط `frameDurationCpuMs P90 < 16.67 ms` و`0` إطارات `> 700 ms`.

---

#### 2) `H1` — تحميل `activeNotes` الكاملة (`SELECT *`) + Regex/WordCount على الخيط الرئيسي + `ObsidianVaultDrawer` الدائم
- **الحالة:** **`CONFIRMED`**.
- **الأدلة من `BASELINE.md` والكود:**
  - `gfxinfo`: `Notes List (1k/10k)` سجّلت **`Janky = 6.25–8.93%`**، `P90 = 36–40 ms`، `P95 = 81–105 ms`، `P99 = 150 ms`، و**`1–2` إطار `> 700 ms`**؛ كما تضاعف `P50` في شاشة `Folders` بمقدار `3×` (من `7 ms` عند `100` إلى **`22 ms`** عند `10,000`)!
  - `Perfetto` (`Notes List 10k`): `Compose:recompose max = 175.12 ms` (`total = 357.1 ms`) و`dispatchInputEvent MotionEvent ACTION_DOWN max = 519.25 ms`!
  - الكود: `MoriyumiDatabase.kt:176-188` يملك أصلاً `observeActiveSummaries()` لكن لا يستهلكه سوى `MainActivity.kt:277`، بينما **10 مواضع** تجمع `vm.activeNotes` الكاملة (`SELECT *`):
    - `NotesAndEditorScreens.kt:271` (`NotesStudioScreen`: فلترة + `extractInlineTags` + `extractWikiLinks` + `content.contains` على الخيط الرئيسي في الأسطر `293-312`؛ وفي صفوف البطاقات `641`، `721`، `755-772` استدعاء `Regex("[#>`*]")` و`wordCount` و`extractWikiLinks` و`extractInlineTags`!).
    - `ObsidianVaultDrawer.kt:124` (مُركّب دائماً داخل `ModalNavigationDrawer` في `MainActivity.kt:384` حتى وهو مغلق، وينفّذ `collectVaultTagCounts` و`sumOf { extractWikiLinks }` و`sumOf { wordCount }` على الخيط الرئيسي في الأسطر `133-136`!) و`ObsidianVaultDrawer.kt:706`.
    - `SettingsVaultAndOrganizeScreens.kt:829`: **داخل حلقة `items(folders)`!** يجمع `vm.activeNotes` لكل مجلد ويعيد فلترة `10k` ملاحظة في كل صف مجلد.
    - `CalendarAndJournalScreen.kt:86`، `ChatAndGamificationScreens.kt:106`، `IdeaForestScreen.kt:115`، `SolarSystemAndEarthScreen.kt:128`، `NotesAndEditorScreens.kt:1210`.
- **اتجاه الإصلاح المحدد (`Minimal Diff`):**
  1. توسيع `NoteSummaryRow` / `NoteSummary` لقراءة الأعمدة المحسوبة مسبقاً من مخطط `RC1 (v7)` (`cachedExcerpt`، `cachedWikiLinksCount`، `cachedInlineTagsJson`، `cachedChecklistDone`، `cachedChecklistTotal`) وتحديثها تلقائياً داخل `MoriyumiStorage` عند كل `upsertNote` (خارج الخيط الرئيسي).
  2. ترحيل `NotesStudioScreen` (قائمة + شبكة + كانبان)، و`SettingsVaultAndOrganizeScreens` (`Folders`: تجميع `folderCounts` مرة واحدة خارج `items(folders)` عبر `activeSummaries`)، و`Calendar`، و`SolarSystem`، و`IdeaForest`، و`ObsidianVaultDrawer` لتستهلك **`vm.activeSummaries`** فقط (لا قراءة لـ `note.content` في أي صف قائمة!).
  3. تفعيل تركيب كسول (`Lazy Drawer Content`) داخل `MainActivity.kt:384` بحيث لا تُجمع بيانات `ObsidianVaultDrawerContent` أو تُحسب إحصاءاتها إلا عندما `drawerState.isOpen || drawerState.targetValue == DrawerValue.Open` (مع إبقاء `ModalDrawerSheet` فارغاً خفيفاً وهو مغلق).
  4. تحويل البحث النصي الكامل في `NotesStudioScreen` إلى `LaunchedEffect(searchQuery)` مع `delay(180L)` يستدعي `vm.storage.searchActiveNoteIds(query)` على `Dispatchers.IO` بدل `note.content.contains(q)` على الخيط الرئيسي.
- **المكسب المتوقع:**
  - `Notes List (1k/10k)`: خفض `Janky %` من `6.25–8.93%` إلى **`< 3%`**، وخفض `P90` من `36–40 ms` إلى **`≤ 15 ms`**، وإنهاء إطارات `> 700 ms` إلى **`0`**، وخفض `ACTION_DOWN` من `519 ms` إلى **`< 25 ms`**.
  - `Folders (10k)`: خفض `P50` من `22 ms` إلى **`≤ 8 ms`**.
- **المخاطر والتخفيف:**
  - *خطر:* ملاحظات قديمة من `v6` قبل إعادة الحفظ قد تحمل `cachedExcerpt = ''` أو `cachedWikiLinksCount = 0`.
  - *تخفيف:* في `observeActiveSummaries()` استخدام `CASE WHEN cachedExcerpt != '' THEN cachedExcerpt ELSE SUBSTR(content, 1, 240) END` + مهمة خلفية لمرة واحدة (`Dispatchers.IO`) لملء الملخصات الناقصة على دفعات (`200` صف/دفعة) دون حجز الخيط الرئيسي.
- **التحقق وحارس عدم التراجع:**
  - **حارس CI / Lint آلي (إلزامي):** اختبار/سكربت ثابت (في `:app:testDebugUnitTest` أو مهمة Gradle `verifyNoListContentReads`) يفحص شاشات القوائم (`NotesStudioScreen`، `FoldersAndTagsScreen`، `ObsidianVaultDrawer`، `CalendarAndJournalScreen`، `SolarSystemAndEarthScreen`) ويُفشل البناء إذا ورد فيها `vm.activeNotes` أو `.content` داخل صفوف `LazyColumn`/`LazyVerticalGrid`/`LazyRow`.
  - اختبارات وحدة `NoteSummaryProjectionTest` للتحقق من حساب `cachedExcerpt` / `cachedWikiLinksCount` / `cachedChecklistDone` عند الحفظ.
  - `Macrobenchmark` `scrollNotesList10k`: شرط `P90 ≤ 16 ms` و`Janky < 3%`.

---

#### 3) `EXTRA-02` — تحميل كامل الخزنة في `MoriyumiViewModel.init` عند الإقلاع (`Cold Startup`)
- **الحالة:** **`CONFIRMED`** (سبب إضافي كشفه قياس الإقلاع البارد وتدقيق `MoriyumiViewModel.kt:150-189`).
- **الأدلة من `BASELINE.md` والكود:**
  - `Cold Startup`: قفز الوسيط من `398 ms` (`1k`) إلى **`536 ms` (`max = 655 ms`)** عند `10,000` ملاحظة.
  - الكود: `MoriyumiViewModel.kt:158` يستدعي `storage.snapshotAllForBackup()` (الذي ينفّذ `SELECT * FROM notes`) في **كل إقلاع للتطبيق** فقط للبحث عن `3` معرّفات تجريبية قديمة (`welcome-note-v4`...).
- **اتجاه الإصلاح المحدد:**
  - إضافة مفتاح `DataStore` أحادي التشغيل `KEY_LEGACY_DEMO_CLEANED`، واستبدال قراءة كامل الجدول باستعلام SQL مباشر `DELETE FROM notes WHERE id IN ('welcome-note-v4', 'guide-wikilinks-v4', 'starter-projects-v4')` يُنفذ مرة واحدة فقط على `Dispatchers.IO`.
- **المكسب المتوقع:** خفض `Cold Startup` عند `10k` بمقدار **`120–160 ms`** (من `536 ms` نحو `≤ 380 ms` قبل `H7`)، وإزالة ذروة استهلاك الذاكرة عند الإقلاع.
- **المخاطر والتخفيف:** *خطر:* بقاء مجلدات تجريبية غير مستخدمة عند مستخدم قديم جداً. *تخفيف:* استعلام `DELETE` مشروط بـ `NOT EXISTS (SELECT 1 FROM notes WHERE folderId = folders.id)` للمجلدات الثلاثة فقط داخل نفس التنظيف أحادي التشغيل.
- **التحقق وحارس عدم التراجع:** اختبار وحدة يتحقق من أن تهيئة `MoriyumiViewModel` لا تستدعي `getAllNotesOnce()` عند ضبط العلم، مع قياس `StartupTimingMetric` في `Macrobenchmark`.

---

#### 4) `H4` — محرر النصوص الضخمة (`200k` حرف): إعادة التقطيع/الدمج والـ Regex على الخيط الرئيسي بكل ضغطة حرف
- **الحالة:** **`CONFIRMED`**.
- **الأدلة من `BASELINE.md` والكود:**
  - `gfxinfo`: `Editor (200k)` سجّلت **`Janky = 3.11–3.60%`**، `P90 = 17–20 ms`، **`P99 = 61 ms`** عبر الأحجام الثلاثة.
  - `Perfetto` (`Editor 200k`): `Choreographer#doFrame max = 5,504.22 ms` (`mean = 77.65 ms`)؛ **`Compose:recompose max = 3,257.33 ms`** (`total = 3,302.7 ms`)؛ `AndroidOwner:measureAndLayout max = 116.17 ms`؛ `Record View#draw() max = 116.26 ms`.
  - الكود (`NotesAndEditorScreens.kt`):
    - السطر `2484-2492`: في وضع الأقسام (`useSectionedMode`)، يستدعي `onValueChange` دالة `MoriyumiMarkdownVaultEngine.joinSections(nextSections)` لإعادة بناء سلسلة `200k` حرف كاملةً **مع كل حرف يُكتب**!
    - السطر `1570-1575`: يعيد `remember(bodyField.text, useSectionedMode)` تشغيل `splitIntoSections(bodyField.text, 8_000)` متزامناً على الخيط الرئيسي فور تغيّر `bodyField.text`!
    - السطر `1933`: يعيد `AudioMarkerParser.extractMarkers(bodyField.text)` مسح `200k` حرف بـ Regex متزامناً على الخيط الرئيسي مع كل ضغطة حرف!
    - السطر `1522-1541`: يجمع `allNotes` الكاملة (`10k`) ويعيد تشغيل `findBacklinks` و`findUnlinkedMentions` عليها مع كل تعديل نصي.
    - السطر `2545`: في `AndroidView(EditText)`، يقارن `et.text.toString() != bodyField.text` مما ينسخ `200k` حرف في كل إعادة تركيب.
- **اتجاه الإصلاح المحدد (`Minimal Diff`):**
  1. **فصل حالة القسم النشط (`Section Buffer`) عن النص الكامل:** إبقاء `sectionsList` كحالة محلية قابلة للتحديث بالمرجع لقسم واحد فقط (`sections[activeSectionIndex] = updatedSec`) أثناء الكتابة دون استدعاء `joinSections()` إلا عند تبديل القسم أو `persistCurrent()` (المؤجّل `500 ms`) أو مغادرة الشاشة؛ مع تقطيع أولي مرة واحدة فقط عند تحميل الملاحظة على `Dispatchers.Default`.
  2. نقل `AudioMarkerParser.extractMarkers` إلى داخل كتلة `asyncIndex` على `Dispatchers.Default` (بشرط `text.contains("[@")` كفحص سريع `O(n)` قبل Regex).
  3. فصل `EditorCanvas` في Composable مستقل معزول عن `elapsedSec` (`1s` timer في السطر `1296`!) وعن `asyncIndex` و`allNotes` حتى لا يعيد مؤقت الثواني أو فهرس الروابط الخلفية تركيب حقل الكتابة كل ثانية!
  4. استبدال `allNotes` في `NoteEditorScreen` بـ `vm.activeSummaries` لـ `openTabNotes` و`wikiSuggestions`، وتأجيل `findBacklinks`/`findUnlinkedMentions` حتى يفتح المستخدم قسم الروابط الخلفية (`showBacklinksExpanded`) أو عبر استعلام SQL مقصور على العنوان (`LIKE '%title%'`) على `Dispatchers.IO`.
  5. في `AndroidView(EditText)` (السطر `2542`): استخدام عدّاد جيل (`externalEditVersion: Int`) بدل `et.text.toString() != bodyField.text` لمنع نسخ `200k` حرف في كل إعادة تركيب.
- **المكسب المتوقع:**
  - القضاء التام على شوكة `Compose:recompose` البالغة `3,257 ms` لتصبح **`< 25 ms`** عند الفتح و**`< 4 ms`** أثناء الكتابة.
  - خفض `Editor (200k)` إلى **`Janky % < 2%`** و`P90 ≤ 12 ms` و`P99 ≤ 20 ms`.
- **المخاطر والتخفيف:**
  - *خطر:* فقدان آخر حروف في القسم النشط عند إغلاق مفاجئ (`ON_PAUSE`) قبل الدمج.
  - *تخفيف:* دالة `materializeFullText()` تُستدعى فوراً داخل `persistCurrent()` المرتبطة مسبقاً بـ `ON_PAUSE` / `ON_STOP` / `onDispose` / المؤقت `15s`، مع اختبار وحدة لدورة التحرير-الدمج-الحفظ.
- **التحقق وحارس عدم التراجع:**
  - اختبار وحدة للتحقق من حفظ التعديل داخل القسم النشط وتطابق `joinSections` وعدم فقدان البيانات عند التبديل والحفظ.
  - `Macrobenchmark` `editorMassive200kScrollAndType`: شرط `P90 ≤ 16 ms` و`P99 ≤ 25 ms` و`Janky < 3%`.

---

#### 5) `H3` + `EXTRA-01` — تكديس الخلفيات (`3` طبقات `Canvas`) + `AtelierAmbientOrbBackdrop` + `AtelierDotBackdrop` + ترجمة مظلّلات GPU (`shader_compile`)
- **الحالة:** **`CONFIRMED`** (بدليل مقارنة مباشرة بين الشاشات + `Perfetto`).
- **الأدلة من `BASELINE.md` والكود:**
  - **الدليل المقارن الحاسم:** شاشة `Settings` (التي **لا تحتوي** على `AtelierAmbientOrbBackdrop` ولا `MoriGlassBackdrop`) حققت **`P50 = 9–10 ms` و`P90 = 12–13 ms`** حتى مع `10,000` ملاحظة، بينما قفزت الشاشات التي ترسم الخلفيات المتحركة/المكدّسة إلى `P50 = 19–30 ms` (`Notes List`: `19–20 ms`، `Kanban`: `20–26 ms`، `Idea Forest`: `26–30 ms`، `Calendar`: `15–16 ms`).
  - `Perfetto` (`Notes List 10k`): `shader_compile + cache miss + driver_link_program = 340.2 ms (max 90.01 ms, n = 17)`، `CircleOp = 137.9 ms (max 90.07 ms)`، `FillRectOp = 79.5 ms (n = 841)`.
  - الكود: `NotesAndEditorScreens.kt:315-317` يكدّس `MoriGlassBackdrop()` + `AtelierAmbientOrbBackdrop()` + `AtelierDotBackdrop()` معاً؛ و`MoriyumiMotion.kt:310-347` يقرأ `pulse` من `infinite.animateFloat` **أثناء التركيب** ويعيد بناء `Brush.radialGradient` بنصف قطر متغيّر كل إطار (مما يبطل ذاكرة الـ shader ويفرض إعادة تركيب كل `16 ms`!)؛ و`MoriyumiComponents.kt:73-89` يرسم `~2,550` دائرة فردية في `AtelierDotBackdrop` في كل تمريرة رسم.
- **اتجاه الإصلاح المحدد (`Minimal Diff` مع الحفاظ على `Mori Glass`):**
  1. توحيد الخلفية في `NotesStudioScreen` إلى طبقة زجاجية واحدة (`MoriGlassBackdrop`) وإزالة تكديس `AtelierAmbientOrbBackdrop()` + `AtelierDotBackdrop()` فوقها (مع الحفاظ التام على وهج الكرات الزجاجية لـ `Mori Glass`).
  2. في `MoriGlassBackdrop` و`AtelierAmbientOrbBackdrop`: تخزين `Brush.radialGradient` داخل `drawWithCache` (تُبنى مرة واحدة عند تغيّر `size` أو `theme` فقط!)، وفي حال الرغبة بنبض هادئ في `AtelierAmbientOrbBackdrop` يتم التحريك حصراً عبر **`Modifier.graphicsLayer { scaleX = ...; scaleY = ...; alpha = ... }`** بقراءة مؤجّلة في مرحلة الرسم (`defer state read`) دون إعادة تركيب ودون تغيير نصف قطر الـ `radialGradient` (إنهاء `shader_compile`!).
  3. في `AtelierDotBackdrop`: استخدام `drawWithCache` مع `ImageShader` لخلية نقطية صغيرة (`36×36 px` تُرسم مرة واحدة في `ImageBitmap` وتُكرّر بـ `TileMode.Repeated`) بدل حلقة `2,550` استدعاء `drawCircle`.
- **المكسب المتوقع:**
  - خفض `P50` في `Notes List` و`Kanban` و`Calendar` و`Idea Forest` بمقدار **`8–12 ms`** (الاقتراب من مستوى `Settings`: `P50 ≈ 9–11 ms`).
  - خفض `shader_compile` و`CircleOp` في `Perfetto` بنسبة **`> 85%`**.
- **المخاطر والتخفيف:** *خطر:* تغيّر طفيف في كثافة الوهج الزجاجي. *تخفيف:* مطابقة ألوان وشفافية `MoriGlassBackdrop` بقيمها الحالية تماماً والتقاط لقطات مقارنة بصرية قبل/بعد في ثيم `Mori Glass` والوضع الداكن والفاتح.
- **التحقق وحارس عدم التراجع:** مقارنة `Perfetto` (`shader_compile` و`CircleOp` count) + `gfxinfo` على `Notes List` و`Kanban` و`Calendar` (`P50 ≤ 12 ms`).

---

#### 6) `H5` — `Modifier.shadow(10.dp)` + تخصيصات `Brush` + `tactilePressScale` (`composed {}`) داخل بطاقات `MoriGlassCard`
- **الحالة:** **`CONFIRMED`**.
- **الأدلة من `BASELINE.md` والكود:**
  - `Perfetto` (`Notes List 10k`): `RenderThread` سجّل **`flush layers = 200.9 ms (max = 97.95 ms)`** و`CircularRRectOp = 102.1 ms (n = 719)`.
  - الكود (`MoriGlassComponents.kt:83-173`): `MoriGlassCard` يمرّر `shadowElevation = 10.dp` (في ثيم `Glass`) لكل بطاقة داخل `LazyColumn`/`LazyVerticalGrid`/`Kanban`؛ و`MoriGlassSurface` ينفّذ `Modifier.shadow(10.dp, shape, clip = false)` (مما يُجبر `RenderThread` على تمريرة ظل/طبقة منفصلة لكل بطاقة متحركة!)، ويستدعي `moriGlassFillBrush()` و`moriGlassBorderBrush()` دون `remember`؛ ويستعمل `Modifier.tactilePressScale` المكتوب بـ `Modifier.composed` (`MoriyumiMotion.kt:86-101`) مع `graphicsLayer` دائم على كل بطاقة حتى أثناء السكون.
- **اتجاه الإصلاح المحدد (الحفاظ التام على هوية `Mori Glass`):**
  1. إضافة معامل `inScrollList: Boolean = false` (أو خفض `shadowElevation` الافتراضي في `MoriGlassCard` داخل القوائم إلى `0.dp` مع الإبقاء على `1.dp` حافة `moriGlassBorderBrush` الانكسارية المضيئة + تدرج `moriGlassFillBrush` الزجاجي + حافة سفلية خفيفة بظل لوني مدمج دون `RenderNode` shadow، بينما تحتفظ البطاقات الثابتة والأزرار العائمة بـ `shadowElevation` كاملاً).
  2. تخزين `fillBrush` و`rimBrush` عبر `remember(containerColor, accentColor, c.isGlass, c.isDark)` في `MoriGlassSurface`.
  3. في `tactilePressScale` (`MoriyumiMotion.kt:86-101`): إزالة إنشاء `graphicsLayer` المكلف عند عدم الضغط أو ترقيته إلى `Modifier.Node` خفيف يطبّق `graphicsLayer` فقط عندما `scale != 1f`.
- **المكسب المتوقع:** خفض `flush layers` في `RenderThread` بنسبة **`> 70%`** (من `200.9 ms` إلى `< 50 ms`) وخفض `Record View#draw()` من `60.5 ms` إلى **`< 15 ms`** مع بقاء مظهر `Mori Glass` مطابقاً بصرياً.
- **المخاطر والتخفيف:** *خطر:* تسطّح البطاقات في الوضع الفاتح عند إزالة الظل. *تخفيف:* الإبقاء على `BorderStroke(1.dp, rimBrush)` المتباين وتعزيز الحافة السفلية `lowSpec` بمقدار طفيف (`0.12f` في الفاتح و`0.10f` في الداكن/الزجاجي) للحفاظ على العمق البصري.
- **التحقق وحارس عدم التراجع:** مقارنة لقطة شاشة بصرية للثيمات الثلاثة + `Perfetto` (`flush layers` و`CircularRRectOp`) + `gfxinfo` على `Notes List` و`Kanban`.

---

#### 7) `H8` + `EXTRA-03` — تضارب إيماءات اللوحات (`Idea Forest` `canvasStuck = True`) + مفاتيح `pointerInput` ذات تردد `60fps` + الكتابة في `MutableState` داخل `DrawScope`
- **الحالة:** **`CONFIRMED`**.
- **الأدلة من `BASELINE.md` والكود:**
  - `gfxinfo` / القياس الميداني: **`Idea Forest` سجّلت `canvasStuck = True` عبر الأحجام الثلاثة (`100` / `1k` / `10k`)** (السحب العمودي فوق اللوحة لا يمرّر الصفحة)، مع `P50 = 26–30 ms`. وشاشة **`Solar System (3D)`** سجّلت `P50 = 18–19 ms` و`P90 = 21–22 ms` و`jank = 1.15%` عند `1k`.
  - الكود:
    - `IdeaForestScreen.kt:387-439` يضع `TreeStudioHeroCard` (التي تحوي `IdeaTreeVisualCanvas`) داخل `LazyColumn` عمودي، بينما `IdeaTreeVisualRenderers.kt:284-300` يستهلك إيماءة `detectTransformGestures` على لمسة الإصبع الواحد مما يحجب التمرير عن `LazyColumn`.
    - `IdeaTreeVisualRenderers.kt:235, 245` يمرّر `latestHits` و`canvasSize` كمفاتيح لـ `pointerInput(...)`، والسطران `305` و`381` يكتبان في `canvasSize` و`latestHits` (`mutableStateOf`) **داخل `Canvas` `DrawScope`** (`EXTRA-03`)!
    - `SolarSystemAndEarthScreen.kt:273, 284` يمرّر `simElapsedSec` (يتغيّر `60` مرة/ثانية!) مع `orreryTilt` و`globeLatDeg` و`globeLonDeg` في مفاتيح `pointerInput(...)` — مما يلغي ويعيد إنشاء `coroutine` الإيماءات كل `16 ms`!
    - `KnowledgeGraphScreen.kt:726` (`latestProjected = projected`) و`970` (`canvasCenter = Offset(...)`) يكتبان في `mutableStateOf` داخل `DrawScope`، والسطر `905` يمرّر `zoom, panOffset` في مفاتيح `pointerInput`؛ وكذلك `DiagramStudioScreen.kt:341`.
- **اتجاه الإصلاح المحدد (`Minimal Diff`):**
  1. في `IdeaTreeVisualRenderers.kt`:
     - السماح بتمرير `LazyColumn` الأب عند السحب بإصبع واحد خارج `isPlacementDragMode` عندما `zoom <= 1.01f` (استهلاك التكبير/التحريك بإصبعين فقط أو عند `zoom > 1.01f` أو داخل وضع ملء الشاشة `showFullscreenCanvas`).
     - تحويل `latestHits` و`canvasSize` إلى كائن حامل عادي غير تفاعلي (`class CanvasHitCache`) داخل `remember { CanvasHitCache() }` بدل `mutableStateOf` (إنهاء `EXTRA-03` وحلقة إعادة التركيب!).
     - إزالة `latestHits` و`canvasSize` من مفاتيح `pointerInput(...)`.
  2. في `SolarSystemAndEarthScreen.kt`: قراءة `simElapsedSec` و`orreryTilt` و`globeLatDeg` و`globeLonDeg` و`stage` عبر `rememberUpdatedState` أو كائن `State` داخل `pointerInput(Unit)` بدل إبطال `pointerInput` كل `16 ms`!
  3. في `KnowledgeGraphScreen.kt` (`:726`, `:905`, `:970`) و`DiagramStudioScreen.kt` (`:341`): نفس التنظيف (حامل عادي لـ `latestProjected` و`canvasCenter`، ومفاتيح `pointerInput` مستقرة).
- **المكسب المتوقع:**
  - `Idea Forest`: تحوّل **`canvasStuck = True` → `False`** بنسبة `100%`، وانخفاض `P50` من `26–30 ms` إلى **`≤ 12 ms`**.
  - `Solar System (3D)`: خفض `P50` من `18–19 ms` إلى **`≤ 11 ms`** وسحب مستمر بلا انقطاع.
- **المخاطر والتخفيف:** *خطر:* صعوبة تدوير `SPHERE_3D` داخل البطاقة المصغرة على الهاتف. *تخفيف:* استهلاك السحب الأفقي (`|dx| > |dy| * 1.3`) لتدوير الكرة `3D` أو التوجيه لزر ملء الشاشة الموجود أصلاً، بينما يمرّ السحب العمودي فوراً لـ `LazyColumn`.
- **التحقق وحارس عدم التراجع:**
  - إعادة تشغيل سكربت القياس على `Idea Forest` والتحقق من `canvasStuck == False` وتغيّر `scrollOffset` بعد السحب.
  - اختبار UI/Instrumentation للتحقق من تمرير الصفحة فوق لوحة الشجرة ومن استمرار السحب في `Solar System` لأكثر من `500 ms` دون إلغاء.

---

#### 8) `H7` — تفعيل `Baseline Profile` + `androidx.profileinstaller:1.4.1` (التحقق الكامل من التوافق)
- **الحالة:** **`CONFIRMED`**.
- **الأدلة من `BASELINE.md`:**
  - `Perfetto` خيط `JIT` (`Compiling baseline`): `Notes List = 224.9 ms (n = 129, max = 137.86 ms)`، `Editor = 5,560.4 ms (ScopedCodeCacheWrite 4,844.3 ms)`، `Knowledge Graph = 3,651.75 ms max`.
  - الإقلاع البارد (`Cold Startup`): `400 ms` (`100`) · `398 ms` (`1k`) · `536 ms` (`10k`).
  - تعذّر تشغيل `:benchmark:connectedBenchmarkAndroidTest` في `Stage 1` عند خطوة `DROP_SHADER_CACHE` بسبب غياب `androidx.profileinstaller:1.4.1` (`ProfileInstallReceiver` أعاد `result=0` بدل `14`).
- **التحقق الصريح من التوافق مع بيئة المشروع (`gradle/libs.versions.toml` & `gradle-wrapper.properties`):**
  - **الإصدارات المثبّتة فعلياً في المستودع:**
    - `AGP = 8.9.1` (`com.android.application` / `com.android.library`)
    - `Kotlin = 2.1.20` (`kotlin-android` + `kotlin.plugin.compose` `2.1.20` + `KSP 2.1.20-2.0.1`)
    - `Gradle Wrapper = 8.13`
    - `composeBom = 2025.04.01` · `compileSdk = 36` · `targetSdk = 36` · `minSdk = 24` · `JVM = 17`
  - **نتيجة فحص التوافق (`VERDICT: FITS CLEANLY — متوافق تماماً بلا أي ترقية لـ AGP/Kotlin/Gradle`):**
    1. **`androidx.profileinstaller:profileinstaller:1.4.1`**: مكتبة تشغيلية مستقلة عن إصدار `AGP`، تدعم `API 24–37` (بما فيها `Android 17` على جهاز الاختبار) وتحل فوراً خطأ `DROP_SHADER_CACHE` (`result=14`) في `:benchmark`.
    2. **إضافة Gradle `androidx.baselineprofile` (`1.3.4` أو `1.4.1`) مع `androidx.benchmark:benchmark-macro-junit4` (بنفس خط الإصدار `1.3.4` أو `1.4.1`)**: متوافقة رسمياً وبشكل كامل مع **`AGP 8.9.1` + `Kotlin 2.1.20` + `Gradle 8.13`** (مع الالتزام بخط `1.3.4` أو `1.4.1` المستقر وتجنّب أي إصدارات ألفا مخصصة لـ `AGP 9.x`).
- **اتجاه الإصلاح المحدد:**
  1. إضافة `androidx.profileinstaller:1.4.1` في `app/build.gradle.kts` (`implementation`) وإضافة `androidx.baselineprofile` (`1.4.1`) في `gradle/libs.versions.toml` و`build.gradle.kts` و`app/build.gradle.kts` وربطها بوحدة `:benchmark`.
  2. كتابة مولّد `BaselineProfileGenerator` يغطي المسارات الحرجة (CUJs): الإقلاع البارد، تمرير `Notes List`، فتح `NoteEditorScreen` والكتابة/التمرير، فتح `Folders`، فتح `KnowledgeGraph`.
  3. توليد `app/src/release/generated/baselineProfiles/baseline-prof.txt` (و`startup-prof.txt`) وتضمينه في بناء `release` و`benchmark`.
- **المكسب المتوقع:**
  - تقليص `Cold Startup` بنسبة **`20–30%`** (تراجع إضافي ~`80–120 ms` ليصل إلى `≤ 300–320 ms`).
  - تقليص زمن تجميع `JIT` أثناء التمرير والكتابة بنسبة **`> 80%`**، وخفض `P95/P99` في الإطارات الأولى بعد الإقلاع.
- **المخاطر والتخفيف:** *خطر:* زيادة طفيفة في حجم `APK` (`~50–150 KB`) أو تسرّب تبعيات الاختبار إلى `release`. *تخفيف:* فحص `aapt2 dump xmltree` على `app-release.apk` للتأكد من وجود `assets/dexopt/baseline.prof` فقط و`0` مراجع لاختبارات `benchmark`.
- **التحقق وحارس عدم التراجع:** تشغيل `:benchmark:connectedBenchmarkAndroidTest` (التحقق من نجاح `DROP_SHADER_CACHE` بـ `result=14`) ومقارنة `CompilationMode.None()` مقابل `CompilationMode.Partial(BaselineProfileMode.Require)` في `StartupTimingMetric` و`FrameTimingMetric`.

---

#### 9) `H2` — تكديس `sharedBounds` + `animateItem` + `StaggeredReveal` على كل صف في `NotesStudioScreen`
- **الحالة:** **`CONFIRMED`** (تأكيد ساكن كامل في `NotesAndEditorScreens.kt:774-792`؛ يُعزل أثره الرقمي بدقة في `Phase 2` بعد `H1`/`H3`/`H5`).
- **الأدلة من `BASELINE.md` والكود:**
  - `Perfetto` (`Notes List 10k`): `AndroidOwner:measureAndLayout max = 39.69 ms` (`total = 118.4 ms`) و`Record View#draw() max = 60.53 ms`.
  - الكود (`NotesAndEditorScreens.kt:774-792`): كل عنصر في `LazyColumn` يكدّس `Modifier.animateItem(...)` + `Modifier.sharedBounds(key = "note-card-${note.id}")` + `StaggeredReveal(index = index)` (التي تنشئ في `MoriyumiMotion.kt:117-132` كائن `Animatable(0f)` و`LaunchedEffect(index)` مع تأخير حتى `256 ms` و`graphicsLayer` لكل بطاقة تُركّب أثناء التمرير السريع!).
- **اتجاه الإصلاح المحدد (`Minimal Diff`):**
  1. قصر `StaggeredReveal` على أول `6` بطاقات مرئية عند الإقلاع الأولي فقط (`index < 6 && !hasAnimatedInitialReveal`) وتعطيله تماماً أثناء التمرير العادي.
  2. إبقاء `sharedBounds` فقط للعنصر المنقور حالياً (`activeTransitionNoteId == note.id`) أو استبداله بانتقال مسار سلس (`MoriyumiNavTransitions`) لتجنّب تسجيل مئات مفاتيح `SharedContentState` أثناء التمرير.
  3. إزالة `animateItem` المخصص الثقيل أو قصره على عمليات التثبيت/الحذف فقط دون إعادة تحريك عند التمرير.
- **المكسب المتوقع:** خفض `measureAndLayout` و`Compose:recompose` أثناء السحب السريع بنسبة **`15–25%`** (خفض `3–6 ms` في `P90/P95`).
- **المخاطر والتخفيف:** *خطر:* فقدان حركة دخول البطاقات عند فتح التطبيق. *تخفيف:* الإبقاء على `StaggeredReveal` لأول `6` بطاقات في الفتح الأول فقط، فتبقى التجربة البصرية فخمة عند الفتح وسلسة تماماً أثناء التمرير.
- **التحقق وحارس عدم التراجع:** `Macrobenchmark` `scrollNotesList10k` قبل/بعد هذا الـ `commit` (تطبيق قاعدة `> 10%` تحسّن أو `revert`).

---

#### 10) `H6` — `53` استدعاء `collectAsState()` مقابل `0` لـ `collectAsStateWithLifecycle()`
- **الحالة:** **`PARTIALLY CONFIRMED`** (مؤكدة ساكنة `100%`: `53` مقابل `0`، ومكتبة `androidx-lifecycle-runtime-compose:2.8.7` مضافة أصلاً في `app/build.gradle.kts:85`؛ لكن أثرها في قياس شاشة واحدة في `BASELINE.md` كان مغطّى بـ `H1`، ويظهر أثرها الحقيقي في الشاشات المحفوظة في الـ backstack والعمل بالخلفية).
- **اتجاه الإصلاح المحدد:** ترحيل كل استدعاءات `StateFlow.collectAsState()` الـ `53` في الشاشات (`NotesAndEditorScreens`، `MainActivity`، `ObsidianVaultDrawer`، `KnowledgeGraphScreen`، `IdeaForestScreen`، `SolarSystemAndEarthScreen`، `SettingsVaultAndOrganizeScreens`، `CalendarAndJournalScreen`، `ChatAndGamificationScreens`، `FlashcardsAndQuoteCardScreens`، `InkNotebookScreen`، `DiagramStudioScreen`) إلى `collectAsStateWithLifecycle()`.
- **المكسب المتوقع:** إيقاف `100%` من عمليات جمع التدفقات وإعادة التركيب للشاشات غير الظاهرة أو عند دخول التطبيق الخلفية، وتقليص استهلاك CPU عند التنقل بين التبويبات (`> 10%` خفض في `recomposition count` عبر التنقل متعدد الشاشات).
- **المخاطر والتخفيف:** *خطر:* تأخر إطارة واحدة عند العودة من الخلفية قبل إعادة الاشتراك. *تخفيف:* التدفقات المعرفة بـ `SharingStarted.WhileSubscribed(5_000)` تحتفظ بآخر قيمة (`StateFlow.value`) فوراً دون وميض فارغ.
- **التحقق وحارس عدم التراجع:** قاعدة Lint/Test تمنع إضافة `collectAsState()` جديد على `StateFlow` في مجلد `ui/screens/`، مع قياس `gfxinfo` عبر سيناريو تبديل التبويبات + التمرير.

---

#### 11) `H9` — قوائم كسولة بلا `key` ثابت (`36` موضعاً) وغياب `contentType`
- **الحالة:** **`PARTIALLY CONFIRMED`** (الفحص الساكن الكامل كشف **`36` موضع `items`/`itemsIndexed` بلا `key`** مقابل `32` ممهوراً بـ `key`؛ قائمة `Notes List` نفسها ممهورة بـ `key` عند الأسطر `613` و`683` و`751`، لذا يتركز الأثر الحقيقي في: وضع القراءة بالمحرر `NotesAndEditorScreens.kt:2427` `readingBlocks`، الفهرس `:3015` `outline`، الوسوم المضمّنة `:940`، شاشة التقويم `CalendarAndJournalScreen.kt:356`، خريطة الحرارة `ChatAndGamificationScreens.kt:284`، والأشرطة التفاعلية).
- **اتجاه الإصلاح المحدد:** إضافة `key = { ... }` ثابت وفريد لكل المواضع الـ `36`، وإضافة `contentType = { ... }` في القوائم غير المتجانسة (خاصة `LazyColumn` وضع القراءة `ReadingBlock::class` وقائمة الملاحظات `note.noteKind`).
- **المكسب المتوقع:** تسريع إعادة استخدام العقد (`Slot Reuse`) في `Reading Mode` و`Calendar` و`Notes List` بنسبة **`10–15%`** في `measureAndLayout` أثناء التمرير بين أنماط بطاقات مختلفة.
- **المخاطر والتخفيف:** *خطر:* تعارض مفاتيح مكررة (`IllegalArgumentException: Key was already used`) في `readingBlocks` أو `inlineTags`. *تخفيف:* استخدام مفاتيح مركّبة مضمونة التفرد مثل `"blk-$index-${block::class.simpleName}"` أو معرّف ثابت + فهرس عند احتمال التكرار، مع اختبار وحدة على `ReadingBlock` مكرر.
- **التحقق وحارس عدم التراجع:** فحص ساكن يتحقق من `0` استدعاءات `items`/`itemsIndexed` بلا `key` في `app/src/main/kotlin/com/moryjin/moriyumi/ui/screens/` + اختبار `Macrobenchmark` لتمرير `Reading Mode`.

---

## 3. ترتيب التنفيذ `Commit-by-Commit` للمرحلة الثانية (`Phase 2 / Stage 5`)

يُنفَّذ الترتيب التالي **بعد هبوط `Stage 3/4 RC1`**، مرتّباً تنازلياً حسب الأثر المقاس، وبقاعدة صارمة: **فرضية واحدة في كل `commit`**.

> ### القاعدة الإلزامية للاحتفاظ أو التراجع (`> 10% Keep / Revert Rule`)
> بعد كل `commit` من الـ `commits` أدناه:
> 1. يُبنى إصدار `:app:assembleBenchmark` ويُعاد القياس على نفس جهاز الاختبار (`HONOR 200 Pro`) عبر `gfxinfo` / `Macrobenchmark` للأحجام `100` / `1,000` / `10,000`.
> 2. **يُحتفظ بالـ `commit` فقط إذا حقق تحسّناً قابلاً للقياس يتجاوز `10%`** على مقياسه المستهدف (`P90` أو `P95` أو `Janky %` أو `Cold Startup` أو خفض `RenderThread`/`JIT`، أو إنهاء عيب قاطع مثل `ANR` في `PERF-05` أو `canvasStuck = True` في `H8`) **دون أي تراجع في الشاشات الأخرى ودون تشويه بصري لـ `Mori Glass`**.
> 3. **أي `commit` لا يحقق عتبة `> 10%` (وليس إصلاحاً لعيب قاطع `ANR`/`Stuck` أو متطلباً بنيوياً لـ `Macrobenchmark` مثل `profileinstaller`) يُلغى فوراً بـ `git revert`** وتُسجَّل النتيجة بشفافية في تقرير `Stage 5`.

| الترتيب | معرّف الـ `Commit` المقترح | النطاق (فرضية واحدة) | الملفات الرئيسية المستهدفة | المقياس المستهدف وعتبة القبول (`> 10%`) |
| --: | :-- | :-- | :-- | :-- |
| **1** | `perf(graph): fix PERF-05 2D/3D knowledge graph ANR & spatial physics` | **`PERF-05`** (+ جزء `EXTRA-03` في `KnowledgeGraphScreen`) | `GraphPhysicsSolver.kt`، `MoriyumiKnowledgeEngine.kt`، `KnowledgeGraphScreen.kt` | إنهاء `ANR` (`0 → ≥60` إطارات عند `10k`)؛ `P99` عند `1k` من `4,050 ms → ≤ 25 ms`؛ `Janky < 3%` |
| **2** | `perf(list): migrate lists & drawer to NoteSummary projection (H1)` | **`H1`** (يستهلك مخطط `RC1 v7` بلا migration إضافي) | `MoriyumiStorage.kt`، `MoriyumiViewModel.kt`، `NotesAndEditorScreens.kt`، `ObsidianVaultDrawer.kt`، `SettingsVaultAndOrganizeScreens.kt`، `MainActivity.kt` + اختبار الحارس | `Notes List (10k)` `P90`: `40 ms → ≤ 16 ms` (`> 60%`)؛ `Janky < 3%`؛ `0` إطارات `> 700 ms`؛ `Folders (10k)` `P50`: `22 ms → ≤ 9 ms` |
| **3** | `perf(startup): remove full-vault backup scan from ViewModel init` | **`EXTRA-02`** | `MoriyumiViewModel.kt`، `MoriyumiDatabase.kt` (استعلام `DELETE` فقط بلا تغيير مخطط)، `MoriyumiStorage.kt` | `Cold Startup (10k)` من `536 ms → ≤ 420 ms` (`> 20%`) |
| **4** | `perf(editor): isolate section buffer & offload markers for 200k notes (H4)` | **`H4`** | `NotesAndEditorScreens.kt` (`NoteEditorScreen` فقط) | إزالة شوكة `Compose:recompose 3,257 ms → < 25 ms`؛ `Editor (200k)` `Janky < 2%` و`P99 ≤ 20 ms` (`> 65%`) |
| **5** | `perf(ui): unify MoriGlass backdrop & cache shaders/dots (H3 + EXTRA-01)` | **`H3`** + **`EXTRA-01`** | `MoriGlassComponents.kt`، `MoriyumiMotion.kt`، `MoriyumiComponents.kt`، `NotesAndEditorScreens.kt` | خفض `P50` في `Notes/Kanban/Calendar` بمقدار `> 25%`؛ خفض `shader_compile` بنسبة `> 80%` |
| **6** | `perf(ui): remove list-item offscreen shadows & cache MoriGlass brushes (H5)` | **`H5`** | `MoriGlassComponents.kt`، `MoriyumiComponents.kt`، `MoriyumiMotion.kt` | خفض `RenderThread flush layers` (`200.9 ms`) و`Record View#draw()` بنسبة `> 30%` مع الحفاظ البصري على `Mori Glass` |
| **7** | `perf(gestures): fix IdeaForest canvasStuck & stabilize pointerInput keys (H8)` | **`H8`** + **`EXTRA-03`** | `IdeaTreeVisualRenderers.kt`، `IdeaForestScreen.kt`، `SolarSystemAndEarthScreen.kt`، `DiagramStudioScreen.kt` | `Idea Forest`: `canvasStuck = True → False` + `P50` خفض `> 35%`؛ `Solar System`: `P50 ≤ 12 ms` (`> 30%`) |
| **8** | `perf(profile): add profileinstaller 1.4.1 & Baseline Profile generation (H7)` | **`H7`** | `gradle/libs.versions.toml`، `build.gradle.kts`، `app/build.gradle.kts`، `:benchmark`، `baseline-prof.txt` | تفعيل `:benchmark` بنجاح (`result=14`)؛ خفض `Cold Startup` بنسبة `> 15%` إضافية وخفض `JIT` بنسبة `> 75%` |
| **9** | `perf(list): scope StaggeredReveal & sharedBounds to avoid scroll overhead (H2)` | **`H2`** | `NotesAndEditorScreens.kt`، `MoriyumiMotion.kt` | خفض `measureAndLayout` / `P95` في `Notes List` بنسبة `> 10%` (وإلا `revert`) |
| **10** | `perf(lifecycle): switch 53 collectAsState calls to collectAsStateWithLifecycle (H6)` | **`H6`** | شاشات `app/src/main/kotlin/.../ui/screens/*.kt` + `MainActivity.kt` | خفض إعادة التركيب في التبويبات الخلفية `> 10%` مع صفر تسرب جمع في الخلفية |
| **11** | `perf(lists): add stable keys & contentType to unkeyed Lazy lists (H9)` | **`H9`** | `NotesAndEditorScreens.kt`، `CalendarAndJournalScreen.kt`، `ChatAndGamificationScreens.kt` وبقية المواضع الـ `36` | خفض زمن `measureAndLayout` في `Reading Mode` و`Calendar` بنسبة `> 10%` (وإلا `revert`) |

---

## 4. المرحلة الثالثة (`Phase 3` — تحسين فيزياء الانزلاق `FlingBehavior`): اختيارية ومعلّقة بموافقة المستخدم

- **الحالة:** **`OPTIONAL — PENDING USER APPROVAL` (غير مفعّلة تلقائياً في `Stage 5`)**.
- **متى تُقترح فقط؟** بعد اكتمال `Phase 2` وتحقيق كل معايير القبول (`Janky < 3%`، `P90 ≤ 16.67 ms`، `0` إطارات `> 700 ms`)، إذا رغب المستخدم بضبط إحساس التباطؤ الفيزيائي للتمرير (`SplineBasedFloatDecayAnimationSpec` / `FlingBehavior` مخصص لمعدل `120 Hz` على القوائم الطويلة مثل `Notes List` و`Reading Mode`).
- **السبب في فصلها:** ضبط `FlingBehavior` يغيّر الإحساس الحركي (`scroll feel`) ولا يعالج اختناقاً في `CPU`/`GPU`؛ لذا لا يُطبّق إلا بقرار وموافقة صريحة من المستخدم وبمقارنة جانبية على الجهاز الحقيقي.

---

## 5. قائمة التحقق الختامية قبل إغلاق `Stage 5`

- [ ] إعادة تشغيل سلسلة `gfxinfo` الكاملة عبر الشاشات الـ `11` × الأحجام (`100` / `1k` / `10k`) وتحديث تقرير المقارنة قبل/بعد (`docs/perf/STAGE5_RESULTS.md`).
- [ ] تشغيل `:benchmark:connectedBenchmarkAndroidTest` بنجاح (`DROP_SHADER_CACHE result=14`) وتسجيل أرقام `StartupTimingMetric` و`FrameTimingMetric`.
- [ ] التقاط آثار `Perfetto` لأسوأ `3` شاشات بعد الإصلاح (`Knowledge Graph`، `Notes List`، `Editor 200k`) لإثبات اختفاء الشوكات الرقمية بالأدلة.
- [ ] التحقق من نجاح جميع الاختبارات: `MoriyumiMigrationContractTest`، `GraphPhysicsSolverTest`، `NoteSummaryProjectionTest`، وحارس عدم قراءة `note.content` في القوائم.
- [ ] فحص `aapt2 dump xmltree` على `app-release.apk` للتأكد من وجود `baseline.prof` فقط و`0` مراجع لـ `BenchmarkVaultSeeder` أو `profileable`.

</div>
