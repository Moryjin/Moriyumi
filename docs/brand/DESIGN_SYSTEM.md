<div dir="rtl" align="right">

# VÆLITH — نظام التصميم والرموز (`Design System · 3-Layer Tokens`)

يعتمد نظام تصميم `VÆLITH` على معمارية من **ثلاث طبقات صارمة (`Primitive → Semantic → Component`)** متزامنة بين أندرويد (`Compose`) والويب (`CSS Variables` / `JSON`):

## 1. مصادر الحقيقة (`Single Source of Truth`)
- **JSON:** `brand/vaelith/design-tokens.json`
- **CSS Variables:** `brand/vaelith/design-tokens.css`
- **Android Kotlin Compose:** `core/ui/src/main/kotlin/com/moryjin/moriyumi/core/ui/theme/VaelithTokens.kt` و`MoriyumiTheme.kt`

## 2. طبقة السمات الخمس في أندرويد (مع توافق 100% مع بيانات `Moriyumi`)
| معرّف Enum المحفوظ (`DataStore`) | الاسم الجديد للمستخدم | الخلفية | السطح | اللون الأساسي | النص الأساسي |
| :-- | :-- | :-- | :-- | :-- | :-- |
| `MORI_GLASS` | **زجاج `VÆLITH`** | `#101019` | `#CC171B31` | `#A78BFA` | `#F2F0F8` |
| `DARK` | **أوبسيديان `VÆLITH`** | `#101019` | `#171B31` | `#A78BFA` | `#E8E2D8` |
| `OBSIDIAN_VIOLET` | **أزرق منتصف الليل** | `#0C1022` | `#171B31` | `#C7B5FF` | `#F2F0F8` |
| `LIGHT` | **عاج `VÆLITH`** | `#F7F4EE` | `#FCFBF8` | `#6D4AE6` | `#101019` |
| `AMOLED` | **فراغ `OLED`** | `#05050A` | `#101019` | `#A78BFA` | `#E8E2D8` |

## 3. قواعد المكونات (`Component Contract`)
- **البطاقات (`Card`):** خلفية `surface-primary`، إطار `1px` (`border-subtle`)، زوايا `20dp`/`20px`، بلا بطاقات متداخلة (`no card inside card`)، وبلا حدود بنفسجية جانبية (`K6`).
- **الأزرار (`Primary CTA`):** خلفية `accent-primary`، نص `accent-on-primary`، زوايا `14dp`/`14px`، انتقال لون/إطار `140ms` دون تكبير مبالغ فيه (`no hover:scale`).
- **الرموز والأيقونات:** استخدام أيقونات متجهة (`VectorDrawable` / `SVG`) حصراً دون استخدام الإيموجي كأيقونات وظيفية.

</div>
