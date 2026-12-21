<div align="center">

<img src="./docs/assets/vn-hero-banner.jpg" alt="VERA NEGM Hero Banner" width="100%" />

# **VERA NEGM**
### **Premium Social Communication Platform — Android + Web**

<p>
  <a href="https://nwemo8373-prog.github.io/Chat4nait/">
    <img src="https://img.shields.io/badge/Live%20Website-GitHub%20Pages-00E5FF?style=for-the-badge&logo=githubpages&logoColor=03060D&labelColor=060A14" alt="Live Website" />
  </a>
  <a href="https://github.com/nwemo8373-prog/Chat4nait/releases/latest">
    <img src="https://img.shields.io/badge/Download-Latest%20APK-FF3B1F?style=for-the-badge&logo=android&logoColor=FFFFFF&labelColor=060A14" alt="Download Latest APK" />
  </a>
  <a href="https://github.com/nwemo8373-prog/Chat4nait/actions">
    <img src="https://img.shields.io/badge/CI%2FCD-GitHub%20Actions-22C55E?style=for-the-badge&logo=githubactions&logoColor=FFFFFF&labelColor=060A14" alt="GitHub Actions" />
  </a>
</p>

<p>
  <img src="https://img.shields.io/badge/Kotlin-Compose%20M3-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Android-SDK%2037-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/Web-HTML5%20%7C%20CSS3%20%7C%20ES6-00E5FF?style=flat-square&logo=html5&logoColor=03060D" alt="Web" />
  <img src="https://img.shields.io/badge/Auth-Google%20Only%20(No%20Guest)-22C55E?style=flat-square&logo=google&logoColor=white" alt="Google Auth" />
  <img src="https://img.shields.io/badge/Backend-Firebase%20%26%20Gemini%20AI-FFCA28?style=flat-square&logo=firebase&logoColor=03060D" alt="Firebase" />
  <img src="https://img.shields.io/badge/Security-Zero--Trust%20Rules-1DA1F2?style=flat-square&logo=shield&logoColor=white" alt="Security" />
</p>

**منصة تواصل اجتماعي ومراسلة فاخرة وحقيقية بالكامل بين Android وWeb — بدون وضع زائر، بحساب Google حقيقي واقتراحات أصدقاء مباشرة**

<br />

<img src="./docs/assets/vn-app-showcase.jpg" alt="VERA NEGM Android and Web Showcase" width="100%" />

</div>

---

<div dir="rtl">

## نظرة عامة

**VERA NEGM** هي منصة تواصل اجتماعي ومراسلة متكاملة بهوية بصرية فاخرة مستقلة (**Deep Navy · Obsidian Black · Electric Cyan · Silver · Crimson VN**). تعمل المنصة بحسابات حقيقية فقط عبر **Firebase Authentication (Google Sign-In)** وقاعدة بيانات **Cloud Firestore** الموحدة بين تطبيق **Android** الأصلي وموقع **Web** التفاعلي المستضاف على **GitHub Pages**.

## الهوية البصرية والشعار

</div>

<div align="center">

| Electric Cyan Edition | Crimson VN Edition | Master Logo Sheet |
| :---: | :---: | :---: |
| <img src="./web/assets/vn-icon-cyan.png" width="128" alt="Electric Cyan Icon" /> | <img src="./web/assets/vn-icon-crimson.png" width="128" alt="Crimson VN Icon" /> | <img src="./web/assets/vn-logo-sheet.png" width="220" alt="VN Logo Sheet" /> |
| الوضع الافتراضي باللون السماوي الكهربائي | نسخة القرمزي المستوحاة من الشعار الأصلي | لوحة الهوية الرسمية لعلامة VERA NEGM |

</div>

---

<div align="center">
  <img src="./docs/assets/vn-ecosystem-banner.jpg" alt="VERA NEGM Unified Ecosystem" width="100%" />
</div>

<div dir="rtl">

## أبرز المميزات الحقيقية المُنفّذة

| القسم | التفاصيل |
| :--- | :--- |
| **تسجيل دخول حقيقي فقط (بدون وضع زائر)** | تمت إزالة وضع الزائر والمعاينة الوهمية بالكامل من تطبيق Android وموقع الويب. الدخول يتم حصرياً عبر **Google Sign-In** (باستخدام `CredentialManager` على Android و`Firebase GoogleAuthProvider` على الويب) مع إنشاء حساب حقيقي وملف شخصي فوري. |
| **اقتراحات إضافة الأصدقاء (مباشرة من Firestore)** | قسم مخصص في تطبيق Android وموقع الويب يعرض الحسابات الحقيقية المسجلة (مع استثناء حسابك الشخصي)، مع أزرار **إضافة صديق / تمت الإضافة** وحفظ القائمة داخل `users/{uid}/following`، وإرسال إشعار حقيقي للطرف الآخر، وزر **مراسلة مباشرة** لفتح محادثة فورية. |
| **مؤثرات وحركات فاخرة في موقع الويب** | هالات إضاءة محيطية متحركة، إضاءة زجاجية تتبع حركة المؤشر (Glass Spotlight)، لمعان انسيابي على الأزرار، خط مسح ليزري متحرك على رمز QR، انتقالات متتابعة ناعمة للبطاقات، إشعارات Toast زجاجية، ونافذة إنشاء محادثة مدمجة، مع دعم `prefers-reduced-motion`. |
| **مقدمة VN السينمائية والنغمات** | مقدمة متحركة بأسلوب Netflix لرسم شعار **V → N** مع مؤثر صوتي مخصص (`vn_intro_whoosh.wav`)، ونغمات إشعارات ورنين مدمجة مستوحاة من **iOS** و**Android**. |
| **الهوية الثلاثية للمستخدم** | اسم عرض + اسم مستخدم فريد `@username` + رمز حساب ثابت **`VN-xxxxxx`** قابل للنسخ والبحث والمشاركة، مع رمز **QR حقيقي (ZXing + CameraX)**. |
| **المراسلة + التفريغ الصوتي بالذكاء الاصطناعي** | تسجيل صوتي بموجة حية وإيقاف مؤقت وسرعة تشغيل `1x / 1.5x / 2x`، وتفريغ صوتي فعلي عبر **Firebase AI Logic (Gemini)** يدعم العربية واللهجة المصرية والإنجليزية. |
| **VERA FEED والقصص** | منشورات عامة حقيقية متزامنة لحظياً بين الهاتف والويب، إعجابات، تعليقات، قصص، إبلاغات، وبطاقات معاينة للروابط. |
| **صلاحيات المالك والتوثيق الأزرق** | صلاحيات المالك والإدارة مضبوطة على البريد الموثّق **`njma6797@gmail.com`** لإدارة شارة التوثيق الزرقاء ومراجعة البلاغات مع سجل تدقيق غير قابل للتعديل (`adminAuditLogs`). |

## حالة ملف Firebase (`google-services.json`)

- الملف **`app/google-services.json`** مضاف ومُدرج فعلياً داخل المشروع ومرتبط بحزمة التطبيق **`com.aistudio.veranegm.kxqmvr`** ومعرّف المشروع **`gen-lang-client-0560888777`** مع شهادة SHA-1 الخاصة بتسجيل دخول Google.
- قواعد الأمان **`firestore.rules`** مُحدّثة ومختبرة (**7/7 اختبارات ناجحة**) ومُطبّقة على قاعدة البيانات الحية.
- لنسخة الويب على GitHub Pages: أضف فقط قيمتي `apiKey` و`appId` العامتين لتطبيق الويب داخل `web/firebase-config.js` من إعدادات مشروعك في Firebase Console، وتأكد من إضافة نطاق **`nwemo8373-prog.github.io`** ضمن **Authorized domains** في قسم Authentication داخل Firebase Console.

## هيكل المشروع

</div>

```text
Chat4nait/
├── index.html                        # نقطة التشغيل الرئيسية على GitHub Pages
├── .nojekyll                         # يمنع Jekyll من عرض README بدلاً من الموقع
├── web/                              # موقع الويب الفاخر (HTML5 / CSS3 / ES Modules)
│   ├── index.html                    # واجهة الويب + تسجيل دخول Google وQR
│   ├── styles.css                    # تصميم زجاجي فاخر + تأثيرات حركة تفاعلية
│   ├── app.js                        # Auth حقيقي + اقتراحات أصدقاء + محادثات + Feed
│   ├── firebase-config.js            # إعدادات Firebase Web
│   └── assets/                       # الأيقونات واللافتات الرسمية
├── app/
│   ├── google-services.json          # ملف ربط Firebase الرسمي لتطبيق Android
│   └── src/main/java/com/example/    # كود Kotlin + Jetpack Compose + Material 3
├── docs/assets/                      # لافتات العرض عالية الدقة لملف README
├── firestore.rules                   # قواعد الأمان Zero-Trust المفعّلة
├── firestore.test.js                 # اختبارات قواعد الأمان (7/7 PASS)
└── .github/workflows/
    ├── build-apk.yml                 # بناء APK تلقائياً ونشره في Releases
    └── deploy-pages.yml              # نشر مجلد web/ على GitHub Pages
```

<div dir="rtl">

## دليل التثبيت والتشغيل السريع

### 1. تثبيت تطبيق Android (APK)
- حمّل أحدث إصدار APK مباشرة من قسم **[GitHub Releases](https://github.com/nwemo8373-prog/Chat4nait/releases/latest)** أو ابنِ المشروع تلقائياً عبر GitHub Actions.
- عند أول تشغيل، اضغط **المتابعة باستخدام Google**؛ سيتم إنشاء ملفك الشخصي وحسابك الحقيقي وتوليد رمز **`VN-xxxxxx`** الخاص بك فوراً.

### 2. استضافة موقع الويب على GitHub Pages
1. من إعدادات المستودع على GitHub افتح **Settings → Pages**.
2. اختر **Deploy from a branch** (`main` / `/ (root)`) **أو** اختر **GitHub Actions** لنشر `web/` مباشرة.
3. تأكد من إدخال `apiKey` و`appId` في `web/firebase-config.js` وإضافة نطاق GitHub Pages في **Firebase Authentication → Authorized domains**.

### 3. تشغيل الاختبارات محلياً

</div>

```bash
# اختبارات قواعد الأمان في Firestore (7/7)
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js

# اختبارات الوحدة وRobolectric لتطبيق Android
./gradlew :app:testDebugUnitTest
```

<div dir="rtl">

## إعدادات الخدمات الإضافية لبيئة الإنتاج

1. **Phone Authentication (SMS OTP):** يتطلب تفعيل الخدمة وخطة الفوترة في Firebase Console (لا يوجد أي OTP وهمي).
2. **Firebase Cloud Messaging (FCM):** لإشعارات الدفع السحابية على الهاتف والمتصفح.
3. **WebRTC / TURN Server:** لإجراء مكالمات صوت وفيديو حقيقية بين الشبكات.
4. **Cloudinary / Cloudflare R2:** استخدم دالة سحابية لإصدار روابط رفع موقّعة مؤقتاً دون وضع أي مفاتيح سرية داخل التطبيق أو الويب.

</div>

---

<details>
<summary><b>English Summary & Technical Stack</b></summary>

<br />

**VERA NEGM** is a unified luxury social communication platform across **Android** (Kotlin, Jetpack Compose, Material 3, CameraX, ZXing, Credential Manager, Firebase Auth/Firestore/AI Logic) and **Web** (`web/`, HTML5/CSS3/ES Modules) with **100% real Firebase accounts** — zero guest/demo bypasses.

- **Real Google Sign-In Only:** Powered by Jetpack `CredentialManager` (Android) and `GoogleAuthProvider` (Web).
- **Primary Owner Admin:** `njma6797@gmail.com` (verified Google email enforced in `firestore.rules`).
- **Live Friend Suggestions:** Queries real Firestore `/users` profiles with persistent `following` edges, in-app follow notifications, and instant DM launch.
- **Luxury Interactive Web UI:** Ambient floating orbs, cursor-tracking specular glass spotlight, shimmer buttons, QR laser scan beam, staggered card reveals, inline modal, and glass toast notifications.
- **Firebase Config Included:** `app/google-services.json` is configured for `com.aistudio.veranegm.kxqmvr` (`gen-lang-client-0560888777`).

</details>

<div align="center">

<br />

**Crafted for VERA NEGM** · Unified Real-Time Android & Web Platform

</div>
