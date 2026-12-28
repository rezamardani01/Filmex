# فیلمکس | Filmex

**دنیای بدون مرز فیلم و سریال**

فیلمکس یک برنامهٔ اندرویدی فارسی برای مرور فیلم و سریال و پخش با Media3 است. رابط با Kotlin، Jetpack Compose و Material 3 نوشته شده و از Android API 24 به بالا پشتیبانی می‌کند.

![نور پروژکتور فیلمکس](app/src/main/res/drawable/theater.jpg)

## گالری تصاویر برنامه

این تصاویر از [اجرای فیلمکس روی شبیه‌ساز Android 14](https://github.com/rezamardani01/Filmex/actions/runs/52353380099) در نسخهٔ `ba348cb` گرفته شده‌اند. برای دیدن فایل اصلی هر تصویر روی آن بزنید. تصویر آغاز برنامه، خانه را در حال بارگذاری نشان می‌دهد.

| بارگذاری اولیه | خانه | مجموعه‌ها |
|:---:|:---:|:---:|
| [![بارگذاری اولیه](docs/screenshots/welcome.png)](docs/screenshots/welcome.png) | [![خانه](docs/screenshots/home.png)](docs/screenshots/home.png) | [![مجموعه‌ها](docs/screenshots/collections.png)](docs/screenshots/collections.png) |

| ژانرها | کشورها | نمایش مجموعه |
|:---:|:---:|:---:|
| [![ژانرها](docs/screenshots/genres.png)](docs/screenshots/genres.png) | [![کشورها](docs/screenshots/countries.png)](docs/screenshots/countries.png) | [![نمایش مجموعه](docs/screenshots/collection.png)](docs/screenshots/collection.png) |

| فیلم‌ها | سریال‌ها | جزئیات فیلم |
|:---:|:---:|:---:|
| [![فیلم‌ها](docs/screenshots/movies.png)](docs/screenshots/movies.png) | [![سریال‌ها](docs/screenshots/series.png)](docs/screenshots/series.png) | [![جزئیات فیلم](docs/screenshots/movie-details.png)](docs/screenshots/movie-details.png) |

| جزئیات سریال | انتخاب فصل و کارت قسمت‌ها | علاقه‌مندی‌ها |
|:---:|:---:|:---:|
| [![جزئیات سریال](docs/screenshots/series-details.png)](docs/screenshots/series-details.png) | [![انتخاب فصل و کارت قسمت‌ها](docs/screenshots/seasons.png)](docs/screenshots/seasons.png) | [![علاقه‌مندی‌ها](docs/screenshots/favorites.png)](docs/screenshots/favorites.png) |

| جستجو | نتایج | فیلترها |
|:---:|:---:|:---:|
| [![جستجو](docs/screenshots/search.png)](docs/screenshots/search.png) | [![نتایج](docs/screenshots/results.png)](docs/screenshots/results.png) | [![فیلترها](docs/screenshots/filters.png)](docs/screenshots/filters.png) |

| تنظیمات | دربارهٔ فیلمکس |
|:---:|:---:|
| [![تنظیمات](docs/screenshots/settings.png)](docs/screenshots/settings.png) | [![دربارهٔ فیلمکس](docs/screenshots/about.png)](docs/screenshots/about.png) |

| کنترل‌های پخش پیش از شروع ویدئو |
|:---:|
| [![کنترل‌های پخش پیش از شروع ویدئو](docs/screenshots/player.png)](docs/screenshots/player.png) |

| تنظیم صدا | تنظیم روشنایی |
|:---:|:---:|
| [![تنظیم صدا](docs/screenshots/volume.png)](docs/screenshots/volume.png) | [![تنظیم روشنایی](docs/screenshots/brightness.png)](docs/screenshots/brightness.png) |

| ژانرها | قسمت‌ها |
|:---:|:---:|
| [![ژانرها](docs/screenshots/genre-browser.png)](docs/screenshots/genre-browser.png) | [![قسمت‌ها](docs/screenshots/episodes.png)](docs/screenshots/episodes.png) |

| دانلودها | بازگشت به خانه |
|:---:|:---:|
| [![دانلودها](docs/screenshots/downloads.png)](docs/screenshots/downloads.png) | [![بازگشت به خانه](docs/screenshots/returned-home.png)](docs/screenshots/returned-home.png) |

در این اجرا پلیر مدت ویدئو را دریافت نکرد و زمان روی ۰۰:۰۰ ماند. بنابراین تصویر پخش فعال یا ادامهٔ تماشا در گالری نیست.

## نصب نسخهٔ آزمایشی

در [ساخت‌های شاخهٔ development](https://github.com/rezamardani01/Filmex/actions/workflows/build-filmex.yml?query=branch%3Adevelopment) یک اجرای سبز را باز کنید. پس از ورود به GitHub، از قسمت Artifacts بستهٔ Filmex-debug را بگیرید. فایل ZIP شامل یک فایل Filmex-debug.apk است.

نسخهٔ 1.0.0 با کد 1 و شناسهٔ `com.filmex.app` کنار نسخهٔ پایه نصب می‌شود. علاقه‌مندی‌ها و تنظیمات برنامهٔ قبلی خودکار منتقل نمی‌شوند.

## راهنمای استفاده

- در منوی شناور «ژانرها» را باز کنید و بین فیلم و سریال جابه‌جا شوید. جستجو از سربرگ خانه و ژانرها باز می‌شود.
- اگر نشانی مستقیم ویدئو با HTTPS و پسوند MP4، MKV، M4V یا WebM موجود است و اجازهٔ ذخیره دارید، پس از انتخاب کیفیت «دانلود داخلی» را بزنید. دانلودها را در تنظیمات مدیریت کنید. حداکثر دو انتقال هم‌زمان اجرا می‌شود.
- گزینهٔ وای‌فای برای دانلودهای جدید اعمال می‌شود و به وای‌فای بدون محدودیت مصرف نیاز دارد. نمایش اعلان به مجوز اندروید وابسته است. فایل‌ها در فضای خصوصی برنامه ذخیره می‌شوند و با حذف برنامه از بین می‌روند.
- اگر سرور اعتبارسنج فایل و پاسخ جزئی معتبر ندهد، ادامه از همان بایت ممکن نیست. پاسخ کامل از ابتدا نوشته می‌شود. دانلود فهرست‌های پخش، محتوای حفاظت‌شده و منابع بدون حجم معلوم پشتیبانی نمی‌شود.
- پیش‌نمایش فقط با لمس کاربر و در صورت دریافت نشانی مستقیم سازگار از فیلدهای `trailer`، `trailer_url` یا `preview_url` شروع می‌شود.


- در خانه، کاورها را ورق بزنید و جزئیات را باز کنید. بخش برترین‌های IMDb فهرست را از سرور دریافت می‌کند. فیلترهای ترکیبی جستجو روی نتایج دریافت‌شده اعمال می‌شوند.
- در فیلم و سریال، ژانر و ترتیب نمایش را انتخاب کنید. کشورها از خانه و جستجو در دسترس‌اند.
- قلب را برای ذخیرهٔ اثر بزنید. فهرست‌های شخصی را در علاقه‌مندی‌ها مدیریت کنید.
- در صفحهٔ فیلم کیفیت پخش را انتخاب کنید. برای سریال ابتدا فصل و قسمت را باز کنید. زبان صدا و زیرنویس به ترک‌های موجود بستگی دارد.
- تاریخچهٔ جستجو روی دستگاه ذخیره می‌شود. برای پاک کردن آن، کادر جستجو را خالی و «پاک کردن تاریخچه» را انتخاب کنید.

نمایش محتوا به دسترسی سرورهای فعلی وابسته است. مجوز نرم‌افزار به محتوای سرویس‌های ثالث تعمیم پیدا نمی‌کند.

[راهنمای توسعه](DEVELOPMENT.md) · [سیستم طراحی](DESIGN_SYSTEM.md) · [گزارش تغییرات](CHANGELOG.md) · [نقشهٔ راه](ROADMAP.md)

[حرکت‌ها](MOTION_DESIGN.md) · [پلیر](PLAYER.md) · [آزمون‌ها](TESTING.md) · [کارایی](PERFORMANCE.md) · [انتشار](RELEASE.md)

## مجوز

این پروژه از [CCloud](https://github.com/code3-dev/CCloud) مشتق شده است. متن کامل [MIT](LICENSE) در برنامه نیز از صفحهٔ درباره قابل مشاهده است.

Copyright (c) 2025 Hossein Pira
