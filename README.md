# خوری‌آموز | Khori Learn

اپلیکیشن اندرویدی آفلاین‌محور برای آموزش، مرور و حفظ **گویش محلی خوری**، ساخته‌شده بر پایه منبع معتبر **«واژه‌نامه خوری» (*Vāže Nāme-ye Xūri*)** گردآورده **دکتر بهرام فره‌وشی** (انتشارات مرکز مردم‌شناسی ایران، وزارت فرهنگ و هنر).

> **Khori Learn** is an offline-first Android app built with **Kotlin & Jetpack Compose (Material 3)** for preserving and learning the Iranian **Khori dialect**, featuring a smart dictionary, **SM-2 spaced repetition flashcards & vocabulary sets**, voice recording & A/B audio comparison, **6 interactive branching stories**, folktales & songs, structured grammar & phonetics, daily quizzes, and optional **dual-mode cPanel sync (MySQL or database-free JSON files)**.

---

## امکانات اصلی (Features)

- **فرهنگ لغت هوشمند و آفلاین (Smart Dictionary)**
  - جست‌وجوی سریع و فازی در واژه خوری (خط فارسی و آوانگاری لاتین)، معنی فارسی، مثال‌ها و توضیحات
  - فیلتر بر اساس ۱۲ دسته‌بندی موضوعی، نوع واژه (اسم، فعل، صفت، قید، عبارت، عدد، ضمیر)، نشان‌شده‌ها، واژگان دشوار، دارای صدا و صف تأیید
  - افزودن، ویرایش و حذف واژگان به همراه تصویر (از طریق انتخابگر امن اندروید بدون نیاز به مجوز گسترده حافظه)

- **فلش‌کارت صوتی و تکرار فاصله‌دار SM-2 (Spaced Repetition Flashcards)**
  - زمان‌بندی علمی **SM-2** با پیش‌نمایش فاصله مرور بعدی روی هر دکمه ارزیابی (`دوباره`، `سخت`، `خوب`، `عالی`)
  - **مجموعه‌های مطالعه (Vocabulary Sets):** نیازمند مرور امروز، همه واژگان، واژگان جدید، دشوار، نشان‌شده‌ها، تسلط کامل، دارای صدا و واژگان داستان‌ها
  - فیلتر دسته‌بندی موضوعی، کارت سه‌بعدی چرخان، تغییر جهت کارت (`خوری ← فارسی` / `فارسی ← خوری`)، حالت بررسی نوشتاری، پخش عادی و آهسته تلفظ، نوار پیشرفت هدف روزانه و آمار دقیق نشست

- **استودیو صوتی، ضبط و مقایسه A/B (Voice Recording & Audio Studio)**
  - ضبط تلفظ کاربر و ذخیره چندین نمونه صوتی برای هر واژه
  - ورود فایل‌های صوتی خارجی (`MP3`، `WAV`، `M4A`)
  - پخش پشت‌سرهم تلفظ مرجع و صدای کاربر با تنظیم سرعت پخش و حالت تکرار
  - تفکیک شفاف بین صدای مرجع گویشور بومی و نمونه موقت ماشینی (TTS)

- **داستان‌های تعاملی، افسانه‌ها و ترانه‌ها (Interactive Stories & Folklore)**
  - ۶ داستان تعاملی شاخه‌ای با ترجمه هم‌ردیف، پخش صوتی خط‌به‌خط و پیوسته، پخش آهسته، ثبت پیشرفت و آزمون درک مطلب
  - داستان‌های اصلی کتاب (شاه عباس، رستم و سهراب و ترانه‌های خوری) همراه با امکان ضبط خوانش کاربر

- **آموزش گرامر و قواعد آوایی (Grammar & Phonetics)**
  - جدول الفبا و واج‌های لاتین واژه‌نامه فره‌وشی، ضمایر، جمع، تصغیر، صفات تفضیلی و عالی، حالت‌ها، صرف افعال و آزمونک‌های آموزشی
  - برچسب شفاف «نیازمند تأیید گویشور بومی» برای مباحثی که در منبع مکتوب کامل نبوده‌اند

- **آزمون روزانه و آمار ماندگاری (Daily Quizzes & Analytics)**
  - ۶ حالت آزمون: خوری به فارسی، فارسی به خوری، شنیداری و تلفظ، جای خالی در جمله، قواعد و گرامر، کاربرد در داستان
  - نمایش نرخ ماندگاری و فراموشی، نمودار پیشرفت مطالعه و فهرست واژگان نیازمند تمرین فوری
  - یادآور روزانه آفلاین با قابلیت شخصی‌سازی ساعت، تعداد دفعات و روزهای هفته

- **پنل مدیریت و خروجی/ورودی داده (Admin & Backup)**
  - بررسی صف تأیید واژگان و صداهای پیشنهادی، مدیریت داستان‌ها و درس‌های گرامری سفارشی
  - پشتیبان‌گیری و بازیابی با فرمت‌های **JSON** و **CSV** (سازگار با اکسل)

---

## منبع علمی و اصالت داده‌ها (Source Attribution)

تمام واژگان پایه، آوانگاری‌ها، صرف افعال، داستان‌ها و ترانه‌ها از کتاب زیر استخراج شده‌اند و هیچ واژه یا قاعده گرامری بدون منبع معتبر ساخته نشده است:

- **واژه‌نامه خوری (*Vāže Nāme-ye Xūri — Glossaire Khūri*)**، گردآورده: **دکتر بهرام فره‌وشی**، مرکز مردم‌شناسی ایران، وزارت فرهنگ و هنر.

---

## معماری و فناوری‌ها (Tech Stack)

| بخش | فناوری |
| --- | --- |
| زبان و UI | Kotlin، Jetpack Compose، Material Design 3 |
| معماری | MVVM با `ViewModel` و `StateFlow` |
| ذخیره‌سازی آفلاین | Room Database (SQLite) و Jetpack DataStore |
| همزمانی و شبکه | Kotlin Coroutines، Flow و OkHttp |
| نمایش تصویر | Coil Compose |
| همگام‌سازی اختیاری | بک‌اند PHP روی cPanel (دوحالته: MySQL یا فایل JSON بدون دیتابیس) |
| انتشار خودکار | GitHub Actions (`.github/workflows/release.yml`) |
| حداقل نسخه اندروید | `minSdk = 24` (Android 7.0+) — `targetSdk = 37` |

### ساختار پوشه‌های پروژه

```text
.
├── .github/workflows/release.yml   # پایپ‌لاین تست، ساخت APK/AAB امضاشده و انتشار Release
├── app/                            # ماژول اصلی اندروید (Kotlin / Jetpack Compose)
│   └── src/main/java/com/example/
│       ├── audio/                  # پخش‌کننده و ضبط‌کننده صدا
│       ├── data/                   # Room، DataStore، داده‌های کتاب فره‌وشی، جست‌وجو و cPanel Sync
│       ├── notifications/          # یادآور هوشمند روزانه
│       ├── ui/                     # صفحات Home، Lexicon، Practice/Flashcards، Stories، Grammar، AudioStudio، Admin و Settings
│       └── viewmodel/              # منطق وضعیت، تکرار فاصله‌دار SM-2، آزمون‌ها و همگام‌سازی
├── cpanel_backend/                 # سرور اختیاری دوحالته PHP (MySQL + File JSON)
├── docs/INSTALL_AND_RELEASE_FA.md  # راهنمای کامل نصب و انتشار نسخه اندروید
└── README.md
```

---

## اجرای محلی و بیلد (Local Build)

**پیش‌نیاز:** JDK 21 و Android SDK.

```bash
# اجرای تست‌های واحد (JVM / Robolectric)
./gradlew :app:testDebugUnitTest

# ساخت نسخه Debug
./gradlew :app:assembleDebug

# ساخت نسخه Release امضاشده (APK و AAB)
KEYSTORE_PATH=/path/to/my-upload-key.jks \
STORE_PASSWORD="YOUR_STORE_PASSWORD" \
KEY_PASSWORD="YOUR_KEY_PASSWORD" \
./gradlew :app:assembleRelease :app:bundleRelease
```

---

## انتشار خودکار با GitHub Actions

فایل `.github/workflows/release.yml` برای تست و تولید خودکار **APK** و **AAB** آماده است. پیش از انتشار نسخه `release`، این سه Secret را در مسیر **Repository Settings → Secrets and variables → Actions** تعریف کنید:

- `ANDROID_KEYSTORE_BASE64`: محتوای Base64 فایل کلید `my-upload-key.jks` (با alias برابر `upload`)
- `STORE_PASSWORD`: رمز Keystore
- `KEY_PASSWORD`: رمز کلید `upload`

برای انتشار نسخه جدید، یک تگ با پیشوند `v` ایجاد و ارسال کنید:

```bash
git tag v1.0.0
git push origin main --tags
```

جزئیات کامل در فایل [`docs/INSTALL_AND_RELEASE_FA.md`](docs/INSTALL_AND_RELEASE_FA.md) آمده است.

---

## همگام‌سازی اختیاری روی هاست اشتراکی cPanel

این اپلیکیشن به‌صورت **۱۰۰٪ آفلاین** کار می‌کند. در صورت نیاز به همگام‌سازی بین چند دستگاه، پوشه `cpanel_backend/` دو حالت ذخیره‌سازی ارائه می‌دهد:

1. **حالت بدون دیتابیس (`file`):** ذخیره امن در فایل‌های JSON قفل‌گذاری‌شده داخل مسیر محافظت‌شده (نیاز به MySQL ندارد).
2. **حالت پایگاه داده (`mysql`):** ذخیره در MySQL با پرس‌وجوهای پارامتری‌شده و پشتیبانی از انتقال داده بین دو حالت (`File ↔ MySQL`).

راهنمای نصب کامل در [`cpanel_backend/README_CPANEL.md`](cpanel_backend/README_CPANEL.md) موجود است.

---

## امنیت و حریم خصوصی (Security & Privacy)

- هیچ کلید API، رمز عبور یا Keystore انتشار در کد منبع یا Git ذخیره نمی‌شود.
- انتخاب تصاویر و فایل‌های صوتی از طریق انتخابگر رسمی اندروید انجام می‌شود تا نیاز به مجوزهای گسترده حافظه نباشد.
- مجوز میکروفون (`RECORD_AUDIO`) تنها هنگام ضبط صدا و مجوز اعلان (`POST_NOTIFICATIONS`) تنها هنگام فعال‌سازی یادآور روزانه درخواست می‌شوند.
- در بک‌اند cPanel، مسیر ذخیره‌سازی JSON با `.htaccess` محافظت شده و کلید مدیریت به‌صورت هش (`password_hash`) نگهداری می‌شود.
