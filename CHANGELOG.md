# فاز دوم فیلمکس

مبنای فاز دوم 06dde67 است. این تغییرات هنوز انتشار عمومی نیستند.

| شناسه | فایل یا مسیر | نتیجه |
| --- | --- | --- |
| e7cded0 | SplashScreen، MainActivity و AppNavigation | لوگوی وسط، نام فارسی و شعار، عبور خودکار بدون دکمه |
| ca53715 | Theme، FilmexLoading و navigation | خط خواناتر، حرکت رفت و برگشت و بارگذاری با نشان فیلمکس |
| b244e6d | BottomNavigation | عنوان همهٔ تب‌ها، نشانگر متحرک و بازخورد لمسی |
| e18e691 | Artwork و res/drawable | تصویرهای برداری ژانر و کارت پرچم کشورها |
| c90b06c | ContentCard و فهرست‌ها | کارت مشترک، امتیاز، ژانر، علاقه و تازه‌سازی کشیدنی |
| d496d64 | Refinement، Filters و SearchScreen | ترکیب فیلتر و مرتب‌سازی نتایج موجود |
| d7fe445 | HomeScreen و Collections | ردیف‌های تنبل و مشاهدهٔ همه با صفحه‌بندی |
| a8fdf27 | Metadata، SingleMovieScreen و SingleSeriesScreen | اطلاعات معتبر، تغییر فصل و نمایش خلاصه |
| eba0aaa | VideoPlayerActivity و PlayerControls | حرکت صدا و نور، قفل، زوم و نوار زمان |
| 16bc008 | WatchHistory و صفحات جزئیات | ثبت موقعیت و حذف پس از ۹۵ درصد |
| c167949 | VideoPlayerActivity | تغییر منبع، رفتن به قسمت بعدی و پخش خودکار اختیاری |
| 024eb13 | Preferences و SettingsScreen | سرعت، بازخورد منو، حافظه و سابقهٔ محلی |
| 3b071d1 | AboutScreen و SettingsScreen | معرفی رضا مردانی، مخزن رسمی، مجوز و بررسی انتشار |
| 8abbdbb | screenshots.yml و capture.py | اجرای شبیه‌ساز و ثبت عکس‌ها در پوشهٔ مستقل |
| 95eba8a | StorageUtils، xml و gitignore | حذف دادهٔ حساس از لاگ، محدود کردن پشتیبان و حفاظت از فایل امضا |
| 67d9f20 | Theme و Preferences | مقیاس نوشته، ترجیح کیفیت و کنترل حرکت |
| 96dcbdb | SingleSeriesScreen | باز شدن تصویر قسمت |
| d96f13a | SingleMovieScreen و SingleSeriesScreen | پیشنهاد بر اساس ژانر مشترک و حذف دکمهٔ پخش بدون منبع |
| 1e18e58 | کنترل‌های پلیر | هماهنگی وضعیت پخش و نمایش پرش زمانی با مدت معتبر |
| 1c5a958 | README و docs/screenshots | گالری ۲۰ تصویر واقعی |

نتیجهٔ تست‌ها و محدودیت‌ها در [گزارش آزمون](TESTING.md) آمده‌اند. مدل‌های سرویس، مسیرهای دریافت، جایگزینی سرورها و تنظیمات امضای انتشار دست‌نخورده‌اند.

# گزارش تغییرات 1.0.0

مبنای مقایسه 965b0fa است. هر شناسه در تاریخچهٔ development به تغییر مستقل اشاره دارد.

| کامیت | فایل یا بخش | اثر و رفتار حفظ‌شده |
| --- | --- | --- |
| 1291f20 | app/build.gradle.kts، Manifest و مسیر Kotlin | شناسه و نسخهٔ مستقل، مجوز MIT در assets، مدل‌های پاسخ حفظ شدند |
| fcc7b0e | res/drawable و Manifest | نشان، بنر، آیکون تطبیقی و تک‌رنگ و تصویر معرفی فشرده |
| 39bb028 | ui/theme و components/Filmex.kt | تم، حالت راست‌به‌چپ و پنل عریض، حفظ انتخاب رنگ و قلم |
| 3c342b4 | MainActivity و SplashScreen | حذف وقفهٔ دوثانیه‌ای، حفظ معرفی اولین اجرا |
| 63ff1c0، d79083d | HomeScreen و navigation | نمایش محتوای دریافتی و ذخیرهٔ مورد انتخابی برای جزئیات |
| 3a08580 | MoviesScreen، SeriesScreen، CountryScreen و SearchScreen | شبکه و کارت مشترک، حفظ بارگذاری صفحه‌ای |
| 1c6e679 | SingleMovieScreen | کاور و پخش سریع با انتخاب کیفیت، حفظ دانلود |
| ecb00bf | SingleSeriesScreen | انتخاب مشترک فصل برای فهرست، پخش و سابقه |
| e0a38ec | SearchViewModel و BaseRepository | لغو درخواست قبلی و تاریخچهٔ پاک‌شدنی، حفظ میزبان‌های جایگزین |
| 4269c48 | VideoPlayerActivity و جزئیات | عنوان پخش و بافر، سقف تلاش خودکار، حفظ Media3 |
| 44c7e24، ccfbde2 | strings.xml، صفحات و ExpandableTextComponent | منابع فارسی و اصلاح خطای کامپایل برچسب کلیپ‌بورد |
| cf1457d | build-filmex.yml و Gradle | تست واحد و کنترل APK عمومی بدون تغییر امضای انتشار |
| f38e0b3 | FavoritesScreen، SettingsScreen و AboutScreen | شبکهٔ فهرست‌ها، بخش تنظیمات و نمایش مجوز |
| 9ce0c30 | LanguageUtils، ViewModelها و تست‌ها | عنوان‌های فارسی، تلاش مجدد صفحهٔ ناموفق، کنترل موارد تکراری |
| dc360ba | SingleSeriesScreen و SidebarNavigation | فهرست تنبل قسمت‌ها، خواندن یک‌بارهٔ سابقه در بازگشت، پیمایش منوی تلویزیون |
| bde2c6e | HomeScreen و components/Filmex.kt | فهرست کشورها، کنترل‌های مشترک و پنل کیفیت |
| d7f68eb | BaseRepository و AppNavigation | استفادهٔ مجدد از اتصال‌ها و کاهش خواندن تنظیمات |
| aed8e2a | VideoPlayerActivity | تم فارسی و حفظ جهت نوار زمان |
| d35400e | DownloadUtils و StorageUtils | پیام فارسی بدون نمایش جزئیات خطای نشانی |
| 7c373a9 | build-appshare.yml | نام Filmex در خروجی تگ، بدون تغییر تنظیمات امضا |

## شواهد آزمون

ساخت‌های GitHub روی [هویت](https://github.com/rezamardani01/Filmex/actions/runs/52255771233)، [جستجو و جزئیات](https://github.com/rezamardani01/Filmex/actions/runs/52296923091) و [پلیر](https://github.com/rezamardani01/Filmex/actions/runs/52297849285) موفق شدند. فراخوانی stringResource در رویداد کپی در 44c7e24 خطای کامپایل داشت. پس از اصلاح، [اجرای ccfbde2](https://github.com/rezamardani01/Filmex/actions/runs/52298487720) یک بستهٔ ۲۵٬۱۹۵٬۵۷۰ بایتی تحویل داد.

[اجرای dc360ba](https://github.com/rezamardani01/Filmex/actions/runs/52298716896) و [اجرای bde2c6e](https://github.com/rezamardani01/Filmex/actions/runs/52298896275) تست‌های JVM و ساخت Debug را گذراندند. این اجراها روی دستگاه واقعی نبوده‌اند. اجرای محلی به دلیل نبود کامپایلر JDK متوقف شد. بررسی‌های باقی‌مانده در [نقشهٔ راه](ROADMAP.md) ثبت شده‌اند.
