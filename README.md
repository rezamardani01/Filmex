# فیلمِکس | Filmex

**دنیای بدون مرز فیلم و سریال**

فیلمکس یک برنامهٔ اندرویدی فارسی برای مرور فیلم و سریال و پخش با Media3 است. رابط با Kotlin، Jetpack Compose و Material 3 نوشته شده و از Android API 24 به بالا پشتیبانی می‌کند.

![نور پروژکتور فیلمکس](app/src/main/res/drawable/theater.jpg)

## گالری تصاویر برنامه

[اجرای Release فاز چهارم روی Android 14](https://github.com/rezamardani01/Filmex/actions/runs/52479088210) · [ویدئوهای واقعی قبل و بعد](BENCHMARK.md#ویدئوها)

| ورود | خانه | فیلم‌ها |
|:---:|:---:|:---:|
| [![ورود](docs/screenshots/phase4/launch.png)](docs/screenshots/phase4/launch.png) | [![خانه](docs/screenshots/phase4/home.png)](docs/screenshots/phase4/home.png) | [![فیلم‌ها](docs/screenshots/phase4/movies.png)](docs/screenshots/phase4/movies.png) |

| سریال‌ها | جزئیات | جستجو |
|:---:|:---:|:---:|
| [![سریال‌ها](docs/screenshots/phase4/series.png)](docs/screenshots/phase4/series.png) | [![جزئیات](docs/screenshots/phase4/movie-details.png)](docs/screenshots/phase4/movie-details.png) | [![جستجو](docs/screenshots/phase4/search.png)](docs/screenshots/phase4/search.png) |

| پلیر | علاقه‌ها | تنظیمات |
|:---:|:---:|:---:|
| [![پلیر](docs/screenshots/phase4/player.png)](docs/screenshots/phase4/player.png) | [![علاقه‌ها](docs/screenshots/phase4/favorites.png)](docs/screenshots/phase4/favorites.png) | [![تنظیمات](docs/screenshots/phase4/settings.png)](docs/screenshots/phase4/settings.png) |

در عکس پلیر، زمان پخش روی صفر است. [آزمون پخش محلی](TESTING.md) پیشرفت واقعی زمان پخش را جداگانه بررسی می‌کند.

### تصاویر تکمیلی نسخهٔ پیشین

[اجرای واقعی Android 14 روی 7fcce9d](https://github.com/rezamardani01/Filmex/actions/runs/52445365160) شامل گوشی، عرض کوچک و نمایشگر بزرگ است. با انتخاب هر عکس فایل اصلی را ببینید. [مقایسهٔ قبل و بعد](docs/COMPARE.md) و [گزارش عملکرد](PERFORMANCE.md) نیز در دسترس‌اند.

| آیکون نصب | انتخاب کیفیت پخش | اقدام‌های تنظیمات |
|:---:|:---:|:---:|
| [![آیکون نصب](docs/screenshots/launcher.png)](docs/screenshots/launcher.png) | [![انتخاب کیفیت پخش](docs/screenshots/play-quality.png)](docs/screenshots/play-quality.png) | [![اقدام‌های تنظیمات](docs/screenshots/settings-actions.png)](docs/screenshots/settings-actions.png) |

| زبان صدا | زیرنویس‌ها |
|:---:|:---:|
| [![زبان صدا](docs/screenshots/player-audio.png)](docs/screenshots/player-audio.png) | [![زیرنویس‌ها](docs/screenshots/player-subtitles.png)](docs/screenshots/player-subtitles.png) |

| ورود | خانه | بازگشت به خانه |
|:---:|:---:|:---:|
| [![ورود](docs/screenshots/welcome.png)](docs/screenshots/welcome.png) | [![خانه](docs/screenshots/home.png)](docs/screenshots/home.png) | [![بازگشت به خانه](docs/screenshots/returned-home.png)](docs/screenshots/returned-home.png) |

| اجرای تازه | ادامهٔ خانه | نتایج کشور |
|:---:|:---:|:---:|
| [![اجرای تازه](docs/screenshots/home-fresh.png)](docs/screenshots/home-fresh.png) | [![ادامهٔ خانه](docs/screenshots/home-more.png)](docs/screenshots/home-more.png) | [![نتایج کشور](docs/screenshots/country-results.png)](docs/screenshots/country-results.png) |

| ژانرهای اصلی | سایر ژانرها | ردیف ژانرها |
|:---:|:---:|:---:|
| [![ژانرهای اصلی](docs/screenshots/genre-browser.png)](docs/screenshots/genre-browser.png) | [![سایر ژانرها](docs/screenshots/more-genres.png)](docs/screenshots/more-genres.png) | [![ردیف ژانرها](docs/screenshots/genres.png)](docs/screenshots/genres.png) |

| کشورها | مجموعه‌ها | نمایش مجموعه |
|:---:|:---:|:---:|
| [![کشورها](docs/screenshots/countries.png)](docs/screenshots/countries.png) | [![مجموعه‌ها](docs/screenshots/collections.png)](docs/screenshots/collections.png) | [![نمایش مجموعه](docs/screenshots/collection.png)](docs/screenshots/collection.png) |

| فیلم‌ها | سریال‌ها | فیلترهای کاتالوگ |
|:---:|:---:|:---:|
| [![فیلم‌ها](docs/screenshots/movies.png)](docs/screenshots/movies.png) | [![سریال‌ها](docs/screenshots/series.png)](docs/screenshots/series.png) | [![فیلترهای کاتالوگ](docs/screenshots/movie-filters.png)](docs/screenshots/movie-filters.png) |

| جزئیات فیلم | مشخصات و داستان | جزئیات سریال |
|:---:|:---:|:---:|
| [![جزئیات فیلم](docs/screenshots/movie-details.png)](docs/screenshots/movie-details.png) | [![مشخصات و داستان](docs/screenshots/movie-metadata.png)](docs/screenshots/movie-metadata.png) | [![جزئیات سریال](docs/screenshots/series-details.png)](docs/screenshots/series-details.png) |

| زیر خلاصهٔ داستان | ردیف‌های کیفیت | علاقه‌های خالی |
|:---:|:---:|:---:|
| [![زیر خلاصهٔ داستان](docs/screenshots/movie-qualities.png)](docs/screenshots/movie-qualities.png) | [![ردیف‌های کیفیت](docs/screenshots/quality-rows.png)](docs/screenshots/quality-rows.png) | [![علاقه‌های خالی](docs/screenshots/favorites-empty.png)](docs/screenshots/favorites-empty.png) |

| انتخاب فصل | قسمت‌ها | علاقه‌مندی‌ها |
|:---:|:---:|:---:|
| [![انتخاب فصل](docs/screenshots/seasons.png)](docs/screenshots/seasons.png) | [![قسمت‌ها](docs/screenshots/episodes.png)](docs/screenshots/episodes.png) | [![علاقه‌مندی‌ها](docs/screenshots/favorites.png)](docs/screenshots/favorites.png) |

| انتخاب کیفیت | دانلود با فیلمکس | مدیریت دانلودها |
|:---:|:---:|:---:|
| [![انتخاب کیفیت](docs/screenshots/download-choice.png)](docs/screenshots/download-choice.png) | [![دانلود با فیلمکس](docs/screenshots/download-options.png)](docs/screenshots/download-options.png) | [![مدیریت دانلودها](docs/screenshots/downloads.png)](docs/screenshots/downloads.png) |

| جستجو | نتایج | فیلترها |
|:---:|:---:|:---:|
| [![جستجو](docs/screenshots/search.png)](docs/screenshots/search.png) | [![نتایج](docs/screenshots/results.png)](docs/screenshots/results.png) | [![فیلترها](docs/screenshots/filters.png)](docs/screenshots/filters.png) |

| تنظیمات | نمایش | پخش |
|:---:|:---:|:---:|
| [![تنظیمات](docs/screenshots/settings.png)](docs/screenshots/settings.png) | [![نمایش](docs/screenshots/settings-display.png)](docs/screenshots/settings-display.png) | [![پخش](docs/screenshots/settings-playback.png)](docs/screenshots/settings-playback.png) |

| سابقه | حافظه | دربارهٔ فیلمکس |
|:---:|:---:|:---:|
| [![سابقه](docs/screenshots/settings-history.png)](docs/screenshots/settings-history.png) | [![حافظه](docs/screenshots/settings-storage.png)](docs/screenshots/settings-storage.png) | [![دربارهٔ فیلمکس](docs/screenshots/about.png)](docs/screenshots/about.png) |

| عرض ۷۲۰ پیکسل | نمایشگر بزرگ |
|:---:|:---:|
| [![عرض ۷۲۰ پیکسل](docs/screenshots/home-720.png)](docs/screenshots/home-720.png) | [![نمایشگر بزرگ](docs/screenshots/home-1920.png)](docs/screenshots/home-1920.png) |

| کنترل‌های پخش آنلاین در انتظار دریافت ویدئو |
|:---:|
| [![کنترل‌های پخش آنلاین در انتظار دریافت ویدئو](docs/screenshots/player.png)](docs/screenshots/player.png) |

| صدا | روشنایی |
|:---:|:---:|
| [![صدا](docs/screenshots/volume.png)](docs/screenshots/volume.png) | [![روشنایی](docs/screenshots/brightness.png)](docs/screenshots/brightness.png) |

در این اجرا تب‌های زبان و زیرنویس بدون ترک در دسترس ثبت شدند. [آزمون جداگانهٔ ۲۰ زیرنویس](TESTING.md) انتخاب گزینهٔ آخر را بررسی کرد. پلیر مدت ویدئو را دریافت نکرد و زمان روی ۰۰:۰۰ ماند. بنابراین تصویر پخش فعال یا ادامهٔ تماشا در گالری نیست.

## سنجش فاز چهارم

[مقایسهٔ قبل و بعد](BENCHMARK.md) · [گزارش بهینه‌سازی](OPTIMIZATION.md) · [سیستم حرکت](MOTION_SYSTEM.md) · [آزمون‌ها](TESTING.md)

## نصب نسخهٔ آزمایشی

در [ساخت‌های شاخهٔ development](https://github.com/rezamardani01/Filmex/actions/workflows/build-filmex.yml?query=branch%3Adevelopment) یک اجرای سبز را باز کنید. پس از ورود به GitHub، از قسمت Artifacts بستهٔ Filmex-debug را بگیرید. فایل ZIP شامل یک فایل Filmex-debug.apk است.

نسخهٔ 1.0.0 با کد 1 و شناسهٔ `com.filmex.app` کنار نسخهٔ پایه نصب می‌شود. علاقه‌مندی‌ها و تنظیمات برنامهٔ قبلی خودکار منتقل نمی‌شوند.

## راهنمای استفاده

- در منوی شناور «ژانرها» را باز کنید و بین فیلم و سریال جابه‌جا شوید. جستجو از سربرگ خانه و ژانرها باز می‌شود.
- اگر اجازهٔ ذخیره دارید، در جزئیات «دانلود» را بزنید، کیفیت را انتخاب کنید و «دانلود با فیلمکس» را بزنید. نشانی‌های HTTP و HTTPS بدون وابستگی به پسوند بررسی می‌شوند. پیوند HTTP رمزگذاری نشده است. برای تکمیل دریافت، نوع پاسخ، حجم و وجود مسیر ویدئویی باید تأیید شوند. دانلودها را در تنظیمات مدیریت کنید. حداکثر دو انتقال هم‌زمان اجرا می‌شود.
- گزینهٔ وای‌فای برای دانلودهای جدید اعمال می‌شود و به وای‌فای بدون محدودیت مصرف نیاز دارد. نمایش اعلان به مجوز اندروید وابسته است. فایل‌ها در فضای خصوصی برنامه ذخیره می‌شوند و با حذف برنامه از بین می‌روند.
- اگر سرور اعتبارسنج فایل و پاسخ جزئی معتبر ندهد، ادامه از همان بایت ممکن نیست. پاسخ کامل از ابتدا نوشته می‌شود. برای HLS، فقط ویدئوی کامل و بدون رمزگذاری با قطعه‌های مستقل MPEG-TS در همان میزبان پشتیبانی می‌شود. فهرست‌های چندکیفیتی اصلی، DASH، پخش زنده، منابع حفاظت‌شده و فایل‌های مستقیم بدون حجم معلوم پشتیبانی نمی‌شوند.
- پیش‌نمایش فقط با لمس کاربر و در صورت دریافت نشانی مستقیم سازگار از فیلدهای `trailer`، `trailer_url` یا `preview_url` شروع می‌شود.
- در خانه، با هر اجرای تازه تا شش فیلم از میان تازه‌ترین فیلم‌های فهرست انتخاب می‌شوند. اگر گزینه‌های کافی باشد، فیلم‌های اجرای قبلی در اولویت پایین‌تری قرار می‌گیرند. «همه ژانرها» صفحهٔ ژانرها را باز می‌کند. برای دیدن عنوان‌های هر کشور، پرچم آن را زیر ردیف ژانرها انتخاب کنید. کشورها و دسته‌ها به موجودی سرویس بستگی دارند. بخش برترین‌های IMDb فهرست را از سرور دریافت می‌کند. فیلترهای ترکیبی فیلم‌ها، سریال‌ها و جستجو روی نتایج دریافت‌شده اعمال می‌شوند.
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
