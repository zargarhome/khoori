# راهنمای نصب و انتشار «خوری‌آموز» (Khori Learn)

این راهنما مخصوص همین پروژه (`com.aistudio.khuridialect.xuriva`) آماده شده و با تنظیمات امضای موجود در `app/build.gradle.kts` کاملاً هماهنگ است.

---

## ۱. پیش‌نیازهای نصب روی گوشی اندروید
- **سیستم‌عامل:** اندروید ۷.۰ (API 24) یا بالاتر (`minSdk = 24`، `targetSdk = 37`).
- **مجوزهای زمان اجرا:**
  - **میکروفون (`RECORD_AUDIO`):** فقط هنگام ضبط تلفظ درخواست می‌شود.
  - **اعلان‌ها (`POST_NOTIFICATIONS`):** روی اندروید ۱۳ به بالا فقط در صورت فعال‌کردن یادآور روزانه درخواست می‌شود.
  - برای انتخاب عکس واژه یا فایل صوتی (MP3/WAV/M4A) از انتخابگر رسمی اندروید استفاده می‌شود و مجوز گسترده حافظه نیاز نیست.

### مراحل نصب فایل APK روی گوشی
1. فایل `app-release.apk` (یا `app-debug.apk` برای تست) را روی گوشی دانلود کنید.
2. روی فایل بزنید و اگر اندروید اجازه خواست، گزینه **«نصب از منابع ناشناس» (Install unknown apps)** را برای مرورگر یا مدیریت فایل فعال کنید.
3. پس از نصب، برنامه **خوری‌آموز** را اجرا کنید؛ تمام واژگان، داستان‌ها و قواعد به‌صورت کاملاً آفلاین در دسترس هستند.

---

## ۲. راه‌اندازی Release Workflow در GitHub Actions

فایل workflow در مسیر زیر ایجاد شده است:
```
.github/workflows/release.yml
```

### گام اول: ساخت کلید امضای انتشار (`my-upload-key.jks`)
در تنظیمات پروژه (`app/build.gradle.kts`) نام مستعار کلید **`upload`** تعریف شده است. یک‌بار روی کامپیوتر خود دستور زیر را اجرا کنید:

```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -alias upload
```

> **مهم:** از فایل `my-upload-key.jks` و رمزهای آن در جای امن نسخه پشتیبان نگه دارید و هرگز آن را در Git آپلود نکنید.

### گام دوم: تبدیل فایل کلید به Base64
- **لینوکس / macOS:**
  ```bash
  base64 -w 0 my-upload-key.jks > keystore.b64
  ```
  *(در macOS از `base64 -i my-upload-key.jks | tr -d '\n' > keystore.b64` استفاده کنید.)*
- **ویندوز (PowerShell):**
  ```powershell
  [Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks")) | Set-Content keystore.b64 -NoNewline
  ```

### گام سوم: تعریف Secrets در مخزن GitHub
به مسیر **Repository Settings → Secrets and variables → Actions → New repository secret** بروید و این ۳ مورد را اضافه کنید:

| نام Secret | مقدار |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | محتوای کامل فایل `keystore.b64` |
| `STORE_PASSWORD` | رمز فروشگاه کلید (Keystore password) |
| `KEY_PASSWORD` | رمز کلید `upload` (Key password) |

### گام چهارم: انتشار نسخه جدید
**روش خودکار (توصیه‌شده برای انتشار نسخه):**
1. در `app/build.gradle.kts` مقادیر `versionCode` و `versionName` را افزایش دهید (مثلاً `versionCode = 2` و `versionName = "1.1"`).
2. تغییرات را ثبت کنید و یک تگ با پیشوند `v` بفرستید:
   ```bash
   git tag v1.1.0
   git push origin main --tags
   ```
3. GitHub Actions به‌صورت خودکار تست‌ها را اجرا می‌کند، فایل‌های امضاشده **APK** و **AAB** را می‌سازد و در بخش **Releases** منتشر می‌کند.

**روش دستی (برای ساخت آزمایشی یا بدون تگ):**
- وارد تب **Actions → Android Release Build → Run workflow** شوید.
- گزینه `release` (برای خروجی امضاشده) یا `debug` (برای تست بدون نیاز به کلید امضا) را انتخاب و اجرا کنید.

---

## ۳. بیلد محلی بدون GitHub (اختیاری)
اگر پروژه را در Android Studio یا خط فرمان محلی دارید (JDK 21):

```bash
# تست واحد
./gradlew :app:testDebugUnitTest

# بیلد Debug
./gradlew :app:assembleDebug

# بیلد Release امضاشده
KEYSTORE_PATH=/path/to/my-upload-key.jks \
STORE_PASSWORD="YOUR_STORE_PASSWORD" \
KEY_PASSWORD="YOUR_KEY_PASSWORD" \
./gradlew :app:assembleRelease :app:bundleRelease
```

خروجی‌ها:
- APK: `app/build/outputs/apk/release/app-release.apk`
- AAB (برای Google Play): `app/build/outputs/bundle/release/app-release.aab`

---

## ۴. همگام‌سازی اختیاری با cPanel
برنامه کاملاً آفلاین کار می‌کند. اگر می‌خواهید همگام‌سازی ابری را فعال کنید، راهنمای نصب بک‌اند PHP/MySQL در فایل `cpanel_backend/README_CPANEL.md` موجود است.

## ۵. نکات قبل از انتشار در مارکت‌ها
- برای **Google Play** فایل **AAB** و برای نصب مستقیم یا مارکت‌های ایرانی فایل **APK** را آپلود کنید.
- هنگام تغییر نسخه جدید، همیشه `versionCode` را یک عدد بیشتر از نسخه قبلی بگذارید و از **همان کلید `my-upload-key.jks`** استفاده کنید.
- در صورت ارسال کلید امضای گم‌شده، امکان به‌روزرسانی اپ روی دستگاه کاربران قبلی وجود نخواهد داشت.
