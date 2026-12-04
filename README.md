# Browser DJ — متصفح أندرويد خاص بك وحدك 🕶

متصفح أندرويد متكامل مبني بـ **Kotlin + Jetpack Compose + WebView**، مصمم ليكون **خاصاً بك وحدك**:
خصوصية حقيقية، تبويبات متعددة، وضع خاص، حظر إعلانات، علامات مرجعية، سجل، وتنزيلات — كل ذلك في تطبيق واحد خفيف.

> **English:** A private, full-featured Android browser built with Kotlin, Jetpack Compose and WebView. Tabs, incognito mode, ad-blocker, bookmarks, history and downloads — made for one person: you.

---

## ✨ المميزات

| الميزة | الوصف |
|---|---|
| 🌐 تصفح كامل | WebView حقيقي: JavaScript، رفع ملفات، كاميرا/مايك، ملء نماذج |
| 🗂 تبويبات | تبويبات متعددة + شاشة عرض شبكية + إغلاق الكل |
| 🕶 وضع خاص | لا سجل، لا كوكيز دائمة، لا كاش — يختفي كل شيء عند الإغلاق |
| 🛡 حظر إعلانات | قائمة حظر مدمجة (DoubleClick, Facebook, Criteo…) |
| 🔖 علامات مرجعية | حفظ/حذف/فتح من شريط الأدوات |
| 🕘 سجل | بحث فوري + حذف فردي أو الكل |
| ⬇ تنزيلات | DownloadManager مع إشعارات |
| 🔍 بحث ذكي | اقتراحات من السجل والعلامات + 5 محركات بحث |
| 🎨 مظهر | فاتح/داكن/النظام + حجم خط قابل للتعديل |
| 📱 مشاركة | استقبال روابط ونصوص من تطبيقات أخرى (Share sheet) |
| 🔄 وضع سطح المكتب | User-Agent لسطح المكتب |
| 🧹 مسح تلقائي | خيار مسح كل البيانات عند الخروج |

---

## 🚀 التشغيل (Android Studio)

### المتطلبات
- Android Studio Hedgehog أو أحدث
- JDK 17
- هاتف/محاكي أندرويد 8.0+ (API 26+)

### الخطوات
1. افتح المشروع في Android Studio: **File → Open → اختر مجلد `Browser-dj`**
2. انتظر Gradle Sync (سيحمّل كل المكتبات تلقائياً)
3. شغّل على جهازك: **Run ▶** أو من الطرفية:
   ```bash
   ./gradlew assembleDebug
   # الـ APK في: app/build/outputs/apk/debug/app-debug.apk
   ```
4. ثبّت الـ APK على هاتفك واستمتع 🕶

> **ملاحظة:** عند فتح المشروع لأول مرة في Android Studio، إذا طلب توليد Gradle Wrapper اختر **Generate**. الملفات الأساسية موجودة في `gradle/wrapper/gradle-wrapper.properties`.

### بناء نسخة الإصدار (Release)
```bash
./gradlew assembleRelease
# app/build/outputs/apk/release/app-release.apk
```

---

## 📁 بنية المشروع

```
Browser-dj/
├── app/src/main/java/com/djbrowser/app/
│   ├── MainActivity.kt          # نقطة الدخول + معالجة الروابط المشاركة
│   ├── BrowserApp.kt            # Application + قاعدة البيانات
│   ├── BrowserViewModel.kt      # إدارة التبويبات والحالة (StateFlow)
│   ├── data/
│   │   ├── AppDatabase.kt       # Room: سجل + علامات مرجعية
│   │   ├── SettingsRepository.kt# DataStore: الإعدادات
│   │   └── AdBlocker.kt         # حظر الإعلانات والمتتبعات
│   ├── model/Models.kt          # TabItem, SearchEngine, ThemeMode
│   ├── ui/
│   │   ├── BrowserScreen.kt     # الشاشة الرئيسية + WebView + الأشرطة
│   │   ├── screens/Screens.kt   # الرئيسية، السجل، العلامات، الإعدادات
│   │   └── theme/Theme.kt       # ألوان وثيم Material 3
│   └── util/BrowserUtil.kt      # تنزيلات، مشاركة، وضع خاص، مسح البيانات
├── preview/                     # معاينة تفاعلية للواجهة (HTML)
└── app/build.gradle.kts         # الاعتماديات والإعدادات
```

---

## 🔒 الخصوصية — كيف تعمل؟

- **الوضع الخاص:** كل تبويب خاص يستخدم `LOAD_NO_CACHE`، يعطّل DOM Storage وقاعدة البيانات، يحظر كوكيز الطرف الثالث، ولا يُحفظ في السجل أبداً.
- **حظر الإعلانات:** كل طلب شبكي يمر عبر `shouldInterceptRequest` — إذا كان المضيف في قائمة الحظر يُرجع رداً فارغاً فوراً.
- **لا خادم خارجي:** كل البيانات (السجل، العلامات، الإعدادات) تُخزن محلياً على جهازك فقط عبر Room + DataStore. لا حسابات، لا تتبع، لا إعلانات منا.
- **مسح تلقائي:** فعّله من الإعدادات لمسح الكاش والكوكيز والسجل عند إغلاق التطبيق.

---

## 🛠 التقنيات

- **اللغة:** Kotlin 2.0
- **الواجهة:** Jetpack Compose + Material 3
- **التصفح:** Android WebView
- **قاعدة البيانات:** Room 2.6
- **الإعدادات:** DataStore Preferences
- **التنقل:** StateFlow + ViewModel
- **الحد الأدنى:** Android 8.0 (API 26) — **الهدف:** Android 14 (API 34)

---

## 📱 معاينة الواجهة

افتح `preview/index.html` في أي متصفح لترى محاكاة تفاعلية لشكل التطبيق (شريط العنوان، التبويبات، الوضع الخاص، القائمة).

---

## 📄 الترخيص

للاستخدام الشخصي. صُنع بـ ❤️ لـ DJ — متصفحك الخاص، قواعدك الخاصة.
