<div dir="rtl" align="right">

# دليل توقيع الإصدارات الرسمي (`Release Keystore`)

لضمان قبول تحديثات التطبيق على `Android` و`Google Play` دون تعارض التوقيع، لا تُحفظ أي مفاتيح توقيع داخل المستودع أبداً؛ بل تُضاف كـ `GitHub Actions Secrets`:

1. أنشئ مفتاح توقيع دائم محلياً (احتفظ بنسخة احتياطية مشفّرة منه في مكان آمن خارج `Git`):
</div>

```bash
keytool -genkeypair -v -keystore release-upload.jks -storetype PKCS12 \
  -keyalg RSA -keysize 4096 -validity 10000 -alias release
```

<div dir="rtl" align="right">

2. حوّل الملف إلى `Base64` وأضف الأسرار الأربعة إلى إعدادات المستودع (`Settings → Secrets and variables → Actions`):
   - `SIRAJ_KEYSTORE_BASE64` (أو `SAKINAH_KEYSTORE_BASE64` / `MORIYUMI_KEYSTORE_BASE64`)
   - `SIRAJ_KEYSTORE_PASSWORD`
   - `SIRAJ_KEY_ALIAS`
   - `SIRAJ_KEY_PASSWORD`
3. بمجرد وجود الأسرار في `GitHub Secrets`، يوقّع مسار `CI` جميع حزم `APK` و`Play Store AAB` تلقائياً بمفتاحك الرسمي.

</div>
