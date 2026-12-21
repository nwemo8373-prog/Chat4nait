# VERA NEGM — Premium Social Communication Platform

منصة تواصل اجتماعي ومراسلة فاخرة موحدة بين **Android (Kotlin + Jetpack Compose)** وموقع **Web (HTML/CSS/JS جاهز لـ GitHub Pages)** باستخدام نفس مشروع **Firebase** ونفس معرّف قاعدة البيانات.

## المميزات المُنفّذة
- **مقدمة VN متحركة بأسلوب Netflix** (`VnSplashIntro` + صوت `vn_intro_whoosh.wav`).
- **استوديو المظهر**: Dark / Light، وهوية **Electric Cyan** أو **Crimson VN** (مستوحاة من الشعار المرفق)، دعم كامل **RTL/LTR** (العربية / الإنجليزية)، وحجم الخط وأشكال الفقاعات.
- **استوديو الأصوات**: نغمات إشعارات ورنين مدمجة مستوحاة من **iPhone (iOS)** و**Android** (مع معاينة فورية).
- **Firebase Auth & Cloud Firestore**: تسجيل دخول Google عبر `CredentialManager`، وحساب آمن مع قواعد Zero-Trust مفعّلة ومختبرة (`firestore.test.js`).
- **هوية ثلاثية**: اسم عرض + `@username` فريد + رمز مستخدم ثابت **`VN-xxxxxx`**.
- **المراسلة + الرسائل الصوتية + التفريغ الصوتي بالذكاء الاصطناعي**: تسجيل صوتي مع Waveform وإيقاف مؤقت وسرعة `1x / 1.5x / 2x`، وتفريغ صوتي حقيقي عبر **Firebase AI Logic (Gemini)** يدعم العربية واللهجة المصرية والإنجليزية.
- **VERA FEED والقصص + Smart Link Cards**: منشورات وصور وفيديوهات وهاشتاجات وقصص وإبلاغات وبطاقات معاينة الروابط.
- **QR Code حقيقي (ZXing + CameraX)**: رمز QR لكل حساب مع الحفظ والمشاركة والتجديد، بالإضافة إلى **تسجيل دخول الكمبيوتر عبر QR**.
- **لوحة المالك والتوثيق الأزرق (Admin Dashboard)**: إدارة التوثيق بالعلامة الزرقاء مع سبب التوثيق وسجل تدقيق `adminAuditLogs` غير قابل للتعديل.
- **توافق كامل مع GitHub Actions بدون `google-services.json`**: قراءة ديناميكية عبر `Resources.getIdentifier(...)` وفحص `FirebaseApp.getApps(context).isNotEmpty()` مع وضع معاينة محلي آمن.

## الإعدادات الخارجية المطلوبة لبعض الخدمات السحابية المتقدمة
1. **Firebase Phone Auth (SMS OTP)**: فعّل Phone Authentication وأضف خطة الفوترة في Firebase Console (تم منع أي OTP وهمي).
2. **Firebase Cloud Messaging (FCM)**: أضف إعدادات الإشعارات السحابية وتبليغ الأجهزة في Firebase Console وWeb VAPID Key.
3. **WebRTC / TURN**: لإجراء مكالمات صوت/فيديو حقيقية بين جهازين عبر الشبكات، اربط خادم إشارات (Signaling) وخادم TURN.
4. **Cloudinary / Cloudflare R2**: أنشئ دالة سحابية (Cloud Function) لإرجاع روابط رفع موقّعة مؤقتاً — **لا تضع مفاتيح السكرت داخل APK أو واجهة الويب أبداً**.

## نشر الموقع على GitHub Pages
1. افتح `web/firebase-config.js` وأضف `apiKey` و`appId` الخاصين بتطبيق الويب من Firebase Console.
2. فعّل GitHub Pages من إعدادات المستودع على المجلد `web/`.

## بناء الـ APK تلقائياً عبر GitHub Actions
الملف `.github/workflows/build-apk.yml` جاهز باستخدام:
- `actions/checkout@v6`, `actions/setup-java@v5` (JDK 21), `gradle/actions/setup-gradle@v6` (`9.3.1`), `actions/upload-artifact@v7`.
- أمر `gradle :app:assembleDebug` مباشرة مع رفع APK كـ Artifact وكـ **GitHub Release** برابط تحميل مباشر.

## تشغيل اختبارات قواعد الأمان وRobolectric
```bash
# اختبارات قواعد Firestore
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js

# اختبارات Robolectric المحلية
./gradlew :app:testDebugUnitTest
```
