# فیلمکس | Filmex

**دنیای سینما، بدون مرز**

فیلمکس یک برنامهٔ اندرویدی فارسی برای مرور فیلم و سریال و پخش با Media3 است. رابط با Kotlin، Jetpack Compose و Material 3 نوشته شده و از Android API 24 به بالا پشتیبانی می‌کند.

![نور پروژکتور فیلمکس](app/src/main/res/drawable/theater.jpg)

## گالری تصاویر برنامه

این تصاویر مستقیماً از اجرای نسخهٔ آزمایشی فیلمکس روی Android Emulator با Android 14 گرفته شده‌اند. برای دیدن هر تصویر در اندازهٔ اصلی، روی آن بزنید.

| ورود و خوشامدگویی | خانه | فیلم‌ها |
|:---:|:---:|:---:|
| [![ورود و خوشامدگویی](docs/screenshots/welcome.png)](docs/screenshots/welcome.png) | [![خانه](docs/screenshots/home.png)](docs/screenshots/home.png) | [![فیلم‌ها](docs/screenshots/movies.png)](docs/screenshots/movies.png) |

| سریال‌ها | جزئیات فیلم | جستجو |
|:---:|:---:|:---:|
| [![سریال‌ها](docs/screenshots/series.png)](docs/screenshots/series.png) | [![جزئیات فیلم](docs/screenshots/movie-details.png)](docs/screenshots/movie-details.png) | [![جستجو](docs/screenshots/search.png)](docs/screenshots/search.png) |

| علاقه‌مندی‌ها | تنظیمات |
|:---:|:---:|
| [![علاقه‌مندی‌ها](docs/screenshots/favorites.png)](docs/screenshots/favorites.png) | [![تنظیمات](docs/screenshots/settings.png)](docs/screenshots/settings.png) |

| پخش‌کننده هنگام انتظار برای شروع ویدئو |
|:---:|
| [![پخش‌کننده](docs/screenshots/player.png)](docs/screenshots/player.png) |

## نصب نسخهٔ آزمایشی

در [ساخت‌های شاخهٔ development](https://github.com/rezamardani01/Filmex/actions/workflows/build-filmex.yml?query=branch%3Adevelopment) یک اجرای سبز را باز کنید. پس از ورود به GitHub، از قسمت Artifacts بستهٔ Filmex-debug را بگیرید. فایل ZIP شامل یک فایل Filmex-debug.apk است.

نسخهٔ 1.0.0 با کد 1 و شناسهٔ `com.filmex.app` کنار نسخهٔ پایه نصب می‌شود. علاقه‌مندی‌ها و تنظیمات برنامهٔ قبلی خودکار منتقل نمی‌شوند.

## راهنمای استفاده

- در خانه، کاورها را ورق بزنید و جزئیات را باز کنید. بخش امتیازها فقط عنوان‌های دریافت‌شده را رتبه‌بندی می‌کند.
- در فیلم و سریال، ژانر و ترتیب نمایش را انتخاب کنید. کشورها از خانه و جستجو در دسترس‌اند.
- قلب را برای ذخیرهٔ اثر بزنید. فهرست‌های شخصی را در علاقه‌مندی‌ها مدیریت کنید.
- در صفحهٔ فیلم کیفیت پخش را انتخاب کنید. برای سریال ابتدا فصل و قسمت را باز کنید. زبان صدا و زیرنویس به ترک‌های موجود بستگی دارد.
- تاریخچهٔ جستجو روی دستگاه ذخیره می‌شود. برای پاک کردن آن، کادر جستجو را خالی و «پاک کردن تاریخچه» را انتخاب کنید.

نمایش محتوا به دسترسی سرورهای فعلی وابسته است. مجوز نرم‌افزار به محتوای سرویس‌های ثالث تعمیم پیدا نمی‌کند.

[راهنمای توسعه](DEVELOPMENT.md) · [سیستم طراحی](DESIGN_SYSTEM.md) · [گزارش تغییرات](CHANGELOG.md) · [نقشهٔ راه](ROADMAP.md)

## مجوز

این پروژه از [CCloud](https://github.com/code3-dev/CCloud) مشتق شده است. متن کامل [MIT](LICENSE) در برنامه نیز از صفحهٔ درباره قابل مشاهده است.

Copyright (c) 2025 Hossein Pira
