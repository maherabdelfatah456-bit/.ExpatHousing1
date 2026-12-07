# ExpatHousing - سكن للمغتربين

تطبيق أندرويد أصيل (Kotlin + XML + SQLiteOpenHelper + Gradle Kotlin DSL) لمساعدة الطلاب المغتربين في مصر على البحث عن سكن جامعي قريب من جامعاتهم دون الحاجة للاتصال بالإنترنت.

## حساب التجربة الجاهز
- **اسم المستخدم:** `student`
- **كلمة المرور:** `123456`

## المواصفات التقنية
- **الحزمة:** `com.example.expathousing`
- **minSdk:** 24 | **compileSdk / targetSdk:** 34 | **Java:** 17
- **الواجهة:** XML كلاسيكي (بدون Compose) + ViewBinding + تصميم عربي كامل RTL.
- **قاعدة البيانات:** `SQLiteOpenHelper` (`HousingDatabaseHelper.kt`) مع تنفيذ جميع العمليات خارج الـ Main Thread وتشفير كلمات المرور بـ `SHA-256 + Salt`.
- **المكتبات:** `androidx.appcompat`, `material`, `constraintlayout`, `recyclerview`, `viewpager2`, `swiperefreshlayout`, `shimmer`, `glide`.

## خطوات التشغيل والبناء
1. افتح مجلد `ExpatHousing` في **Android Studio**.
2. تأكد من ضبط `sdk.dir` في `local.properties` ليشير إلى مسار Android SDK لديك.
3. لبناء ملف التثبيت `app-debug.apk`:
   ```bash
   ./gradlew assembleDebug
   ```
   سيتم إنتاج الملف في: `app/build/outputs/apk/debug/app-debug.apk`.
4. لتشغيل اختبارات الوحدة وRobolectric:
   ```bash
   ./gradlew testDebugUnitTest
   ```
5. لتشغيل اختبارات Espresso على جهاز متصل أو محاكي:
   ```bash
   ./gradlew connectedDebugAndroidTest
   ```
