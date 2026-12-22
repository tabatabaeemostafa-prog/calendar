# تقویم شمسی (Android)

اپلیکیشن تقویم جلالی/شمسی ایرانی با Kotlin و Jetpack Compose. این پروژه به‌صورت آفلاین کار می‌کند و برای نمایش تقویم، تبدیل تاریخ، تعطیلات و مناسبت‌ها به اینترنت نیاز ندارد.

## ویژگی‌ها

- نمایش تقویم ماهانه شمسی (شروع هفته از شنبه)
- رابط کاربری فارسی و راست‌به‌چپ (RTL)
- نمایش عدد روز شمسی (فارسی) و روز میلادی (انگلیسی) در هر خانه
- مشخص کردن روز جاری و روز انتخاب‌شده
- دکمه‌های «ماه قبلی»، «ماه بعدی» و «امروز» با برچسب دسترسی‌پذیری
- نمایش اطلاعات روز انتخاب‌شده (تاریخ کامل شمسی، تاریخ کامل میلادی، وضعیت روز، مناسبت‌ها)
- مشخص کردن جمعه‌ها و تعطیلات رسمی
- داده‌های مناسبت‌ها/تعطیلات به‌صورت محلی (JSON داخل `assets`)
- بدون مجوز اینترنت و بدون درخواست شبکه

## مشخصات فنی

- Language: Kotlin
- UI: Jetpack Compose + Material 3
- Architecture: MVVM + Repository
- Min SDK: 24
- Target SDK: 35
- Compile SDK: 35
- Build System: Gradle (Kotlin DSL) + Version Catalog (`gradle/libs.versions.toml`)
- Package: `com.example.shamsicalendar`

## ساختار پروژه

```text
app/
  src/main/
    AndroidManifest.xml
    assets/
      holidays.json
    java/com/example/shamsicalendar/
      MainActivity.kt
      data/
        local/
          HolidayLocalDataSource.kt
          AssetHolidayLocalDataSource.kt
        model/
          HolidayEvent.kt
        repository/
          HolidayRepository.kt
      domain/
        model/
          CalendarDay.kt
          DayEvent.kt
          GregorianDate.kt
          ShamsiDate.kt
        util/
          CalendarMonthCalculator.kt
          DateUtils.kt
          JalaliConverter.kt
      ui/
        calendar/
          CalendarScreen.kt
          CalendarUiState.kt
          CalendarViewModel.kt
          components/
            CalendarGrid.kt
            DayDetailsCard.kt
            WeekDayHeader.kt
        theme/
          Color.kt
          Theme.kt
          Type.kt
    res/
      values/strings.xml
      values/themes.xml
  src/test/java/com/example/shamsicalendar/
    CalendarMonthCalculatorTest.kt
    HolidayRepositoryTest.kt
    JalaliConverterTest.kt
```

## معماری و جریان داده

- **Domain/Util**: تبدیل تاریخ جلالی/میلادی، محاسبات ماه/هفته، قالب‌بندی فارسی.
- **Data**: خواندن فایل `assets/holidays.json` و تبدیل به مدل داده.
- **Repository**: کش در حافظه و ارائه رویدادها بر اساس تاریخ شمسی.
- **ViewModel**: نگهداری وضعیت ماه نمایش‌داده‌شده، روز جاری، روز انتخاب‌شده و ساخت جدول ماه.
- **UI (Compose)**: نمایش هدر ماه، جدول تقویم، و کارت اطلاعات روز انتخاب‌شده.

## روش تبدیل تاریخ

تبدیل تاریخ در `JalaliConverter` با الگوریتم مبتنی بر **Julian Day Number (JDN)** پیاده‌سازی شده است و شامل تبدیل دوطرفه میلادی/شمسی است.

مرجع الگوریتمی پیاده‌سازی:
- الگوریتم متداول تبدیل جلالی (معادل منطق مرجع پروژه `jalaali-js`)
- توضیحات عمومی الگوریتم جلالی (از جمله کارهای Borkowski در زمینه تقویم ایرانی)

قابلیت‌های پوشش‌داده‌شده:
- تبدیل میلادی به شمسی
- تبدیل شمسی به میلادی
- تشخیص سال کبیسه شمسی
- تعداد روزهای ماه‌های شمسی (۱ تا ۶: ۳۱ روز، ۷ تا ۱۱: ۳۰ روز، اسفند: ۲۹/۳۰)
- محاسبه روز هفته (شنبه تا جمعه)
- محاسبه جایگاه روز اول ماه در جدول هفت‌ستونه
- ساخت ردیف‌های پویا برای ماه

> نکته: تاریخ امروز در زمان اجرا از تاریخ/منطقه زمانی دستگاه خوانده می‌شود (در کد ثابت نشده است).

## داده‌های مناسبت‌ها و تعطیلات

- فایل داده: `app/src/main/assets/holidays.json`
- بازه پشتیبانی: **۱۴۰۰ تا ۱۴۱۰** (شمسی)
- تاریخ آخرین به‌روزرسانی داده: **2026-12-22**

### منبع داده

- داده‌ها از **تقویم رسمی ایران (time.ir)** استخراج شده‌اند؛ به‌طور مشخص از مجموعه‌داده `alirezadesh/jalali_calendar` که نسخه JSON سالانه تقویم time.ir را منتشر می‌کند:
  - https://github.com/alirezadesh/jalali_calendar
- تعداد رکوردهای ثبت‌شده: **۳۱۲۱ مناسبت** برای سال‌های ۱۴۰۰ تا ۱۴۱۰، شامل **۳۱۳ رکورد تعطیل رسمی** (غیر از جمعه‌ها؛ جمعه‌ها در خود برنامه به‌صورت هفتگی تشخیص داده می‌شوند).
- شامل تعطیلات رسمی ثابت شمسی (نوروز، ۱۲ فروردین، ۱۳ فروردین، ۱۴ و ۱۵ خرداد، ۲۲ بهمن، ۲۹ اسفند)، تعطیلات رسمی قمری (ولادت امام علی و روز پدر، عید فطر، عید قربان، عاشورا، تاسوعا، مبعث، غدیر و ...)، مناسبت‌های مذهبی و مناسبت‌های ایرانی.
- تاریخ‌های قمری مطابق اعلام تقویم رسمی time.ir هستند (ممکن است با تقویم‌های قمری خارجی مانند ام‌القری یک روز اختلاف داشته باشند).

### محدودیت‌ها

- رویدادهای بین‌المللی که در منبع با تاریخ میلادی انگلیسی علامت‌گذاری شده‌اند (مثل رویدادهای جهانی) در فایل نهایی حذف شده‌اند تا فهرست مناسبت‌ها شلوغ نشود.
- رویداد تکراری «جمعه» از داده حذف شده است؛ جمعه‌ها با منطق تقویم به‌عنوان «تعطیل هفتگی» تشخیص داده می‌شوند.
- برای مناسبت‌های قمری، وابستگی به اعلام رسمی (از جمله مشاهده هلال در برخی موارد) وجود دارد؛ بنابراین برای استفاده حیاتی باید با تقویم رسمی همان سال تطبیق نهایی شود.
- خارج از بازه ۱۴۰۰ تا ۱۴۱۰، برنامه همچنان تقویم و تبدیل تاریخ را نمایش می‌دهد، اما پیام «داده مناسبت‌ها برای این سال در دسترس نیست» نمایش داده می‌شود.

### روش افزودن مناسبت/سال جدید

1. فایل `app/src/main/assets/holidays.json` را باز کنید.
2. یک آبجکت جدید در آرایه `events` اضافه کنید:

```json
{
  "year": 1411,
  "month": 1,
  "day": 1,
  "title": "عنوان مناسبت",
  "isOfficial": true,
  "isHoliday": true,
  "holidayType": "official",
  "gregorianDate": "2032-03-20"
}
```

3. فیلدها:
   - `year/month/day`: تاریخ شمسی
   - `title`: عنوان فارسی
   - `isOfficial`: رسمی بودن مناسبت
   - `isHoliday`: تعطیل بودن
   - `holidayType`: `official` یا `weekly` یا `null`
   - `gregorianDate`: اختیاری (مرجع)

4. در صورت افزایش بازه سال‌ها، ثابت‌های `SUPPORTED_YEAR_START/END` در `HolidayLocalDataSource` و توضیحات README را به‌روزرسانی کنید.

## اجرای پروژه (Android Studio)

1. Android Studio را باز کنید.
2. گزینه **Open** را بزنید و پوشه ریشه پروژه (`C:\p\date` یا مسیر کپی‌شده پروژه) را انتخاب کنید.
3. صبر کنید Gradle Sync انجام شود (نیاز به Android SDK و اینترنت برای دانلود وابستگی‌های Gradle/Android در اولین Sync ممکن است وجود داشته باشد).
4. یک دستگاه/شبیه‌ساز Android انتخاب کنید.
5. برنامه را Run کنید.

## دستورات Build (خط فرمان)

پیش‌نیازها:
- JDK 17
- Android SDK (Platform 35 + Build Tools سازگار)
- تنظیم `local.properties` با مسیر SDK (مثال ویندوز):

```properties
sdk.dir=C\:\\Users\\<USER>\\AppData\\Local\\Android\\Sdk
```

### اجرای تست‌های واحد

```powershell
.\gradlew.bat test
```

### ساخت APK دیباگ

```powershell
.\gradlew.bat assembleDebug
```

خروجی APK:
- `app/build/outputs/apk/debug/app-debug.apk`

### ساخت APK ریلیز (امضای release جداگانه لازم دارد)

```powershell
.\gradlew.bat assembleRelease
```

## وضعیت Build و فایل APK

پروژه با موفقیت Build شد و تمام تست‌های واحد (۲۱ تست) بدون خطا اجرا شدند.

- فایل APK دیباگ آماده نصب در ریشه پروژه: **`ShamsiCalendar-debug.apk`**
- مسیر خروجی Gradle: `app/build/outputs/apk/debug/app-debug.apk`
- امضای APK با `apksigner` تأیید شد و مجوز اینترنت در آن وجود ندارد.

نکته: Gradle 8.9 با JDK 25 سازگار نیست؛ برای Build از **JDK 17** (یا نسخه ۸ تا ۲۲) و Android SDK Platform 35 + Build-Tools استفاده کنید.

## تست‌ها

تست‌های واحد شامل موارد زیر هستند:
- تبدیل تاریخ میلادی به شمسی و برعکس (تاریخ‌های مرجع)
- تشخیص سال کبیسه
- تعداد روزهای ماه‌ها
- محاسبه روز هفته
- محاسبه جایگاه روز اول ماه در جدول
- محاسبه تعداد ردیف‌های تقویم
- ناوبری ماه قبل/بعد
- تشخیص روز جاری در جدول
- تشخیص جمعه
- تشخیص تعطیل رسمی
- رفتار داده‌ها وقتی مناسبت/سال پشتیبانی‌شده وجود ندارد

## نکات حریم خصوصی و آفلاین

- برنامه بدون اینترنت کار می‌کند.
- مجوز اینترنت در Manifest وجود ندارد.
- هیچ API/سرور خارجی فراخوانی نمی‌شود.
- داده‌ها فقط از فایل محلی داخل اپ خوانده می‌شوند.
