# راهنمای توسعه

## ابزار و فرمان‌ها

JDK 17، Android SDK 36 و Build Tools 36.0.0 لازم‌اند. مسیر SDK را در ANDROID_HOME یا local.properties محلی تنظیم کنید. از Wrapper پروژه استفاده کنید.

```powershell
git switch development
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug -PfilmexUniversalDebug --stacktrace
```

در لینوکس از `./gradlew` استفاده کنید. خروجی پیش از تغییر نام در `app/build/outputs/apk/debug/` قرار دارد. پرچم بالا تفکیک ABI را در همان اجرای Gradle خاموش می‌کند. آن را به دستور ساخت انتشار اضافه نکنید.

[گردش کار تست](.github/workflows/build-filmex.yml) با Push به development یا اجرای دستی، متادیتا را از نظر تعداد خروجی و خالی بودن فیلترها بررسی می‌کند، SHA-256 را ثبت می‌کند و تنها Filmex-debug.apk را تحویل می‌دهد. اجرای دستی از رابط GitHub به وجود گردش کار در شاخهٔ پیش‌فرض نیز وابسته است. مسیر انتشار تگ جداست. از کلیدهای شخصی یا فایل‌های تنظیمات محرمانه در Git استفاده نکنید.

## مسیر داده

ریشهٔ کد در `app/src/main/java/com/filmex/app` است.

1. MainActivity تم و ناوبری را می‌سازد. AppNavigation مدل‌های نمای مشترک کاتالوگ را نگه می‌دارد.
2. مخزن‌های data/repository از یک کلاینت OkHttp استفاده می‌کنند. BaseRepository ابتدا سرور اصلی را می‌آزماید و در خطا میزبان‌های بعدی را به ترتیب بررسی می‌کند. لغو coroutine درخواست جاری را لغو می‌کند.
3. پیش از ورود به single_movie یا single_series، مدل انتخابی در StorageUtils ذخیره می‌شود. مسیر فقط شناسه را حمل می‌کند.
4. شناسه‌های سریال، فصل و قسمت همراه نشانی پخش به VideoPlayerActivity داده می‌شوند. فایل watched_episodes فقط وضعیت مشاهده را ثبت می‌کند.
5. جستجو ۴۰۰ میلی‌ثانیه پس از آخرین ویرایش یا بلافاصله با تأیید کاربر ارسال می‌شود. حداکثر هشت عبارت موفق محلی نگهداری می‌شوند.

## کنترل کیفیت

تست‌های JVM در [LanguageUtilsTest](app/src/test/java/com/filmex/app/LanguageUtilsTest.kt) پوشش عنوان، ارقام و سابقه را دارند. پیش از انتشار، سناریوهای [نقشهٔ راه](ROADMAP.md) را روی دستگاه اجرا کنید. در گزارش خرابی نشانی کامل پخش، کلید API و دادهٔ کاربران را درج نکنید.
