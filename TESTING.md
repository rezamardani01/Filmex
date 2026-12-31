# Development verification after 1.0.5

Run unit tests with ./gradlew :app:testDebugUnitTest and lint with ./gradlew :app:lintRelease. Release checks also build the R8 APKs and bundle and query vulnerability advisories for resolved runtime components. The preview uses a separate application ID and a CI debug certificate. Official signing and publication are outside this workflow.

The device workflow uses clean Android emulators. Its catalogue and gallery tests require explicit runner arguments. They are separate from the queue suite and must not be counted as additional offline passes. The scripts change network, display and notification settings and install test builds. Use a disposable AVD only.

| Test | What it checks |
| --- | --- |
| Catalogue probe | Counts real fields and validates genre IDs and observed year and score order through the app repositories. No API responses are archived. |
| Archive | Opens both lists, selects a server genre and score ordering, opens the advanced controls, clears the query and visits the empty library. Rapid filtering checks stale requests, the second page and country results. |
| Following | Uses a real show and stages the arrival of its last known episode ID. Exercises an incomplete response, a second unchanged scan, the notification channel, cold and warm navigation and removal. A separate local fixture tests denied permission and mark/unmark across an app reinstall with data retained. |
| Playback | A silent test pattern exercises the real Media3 player. A private loopback TLS server serves video bytes, playlists, segments and redirects. A separate self-signed endpoint must fail and offer a working alternative. No trust store is changed on the device. |
| Online comparison | The development player and the earlier CCloud configuration request the same sample from the catalogue. Filmex must advance on both the movie and the series. Reference playback is recorded for diagnosis. The comparison player is injected into the disposable test build only. |
| Queue | Requires a real cellular default route on the emulator, tests the Wi-Fi gate, confirmation and concurrent transfers. The route precondition can fail before the test suite starts. |

## What the runs showed

- The [Android 14 integration run](https://github.com/rezamardani01/Filmex/actions/runs/52902995848/job/163782014044) exercised the live catalogue, the notification flow, the alternative source, temporary 503 response, redirects, MP4, HLS, DASH and persisted state. A [previous run](https://github.com/rezamardani01/Filmex/actions/runs/52901928054/job/163778512406) exposed an intermittent navigation exception and data left over from the failed alert test. The notification handler now waits for the destination to resume. The permission test starts with fresh app data on the disposable emulator.
- The [offline report](https://github.com/rezamardani01/Filmex/actions/runs/52902995834) contains 25 cases. Sixteen ran and passed. Nine were explicitly skipped here because they require the dedicated catalogue and feature jobs. These cases are checked in the [device workflow](https://github.com/rezamardani01/Filmex/actions/runs/52902995848).
- [Tablet](https://github.com/rezamardani01/Filmex/actions/runs/52902995848/job/163782014059) and [small phone](https://github.com/rezamardani01/Filmex/actions/runs/52902995848/job/163782013761) captures showed the PiP video over Filmex. The small AVD used a font scale of 1.3. [Android TV](https://github.com/rezamardani01/Filmex/actions/runs/52902995848/job/163782013983) kept fullscreen playback and the center key toggled pause and resume. Archive actions use Compose semantics. Physical remote traversal remains a manual check.
- On the first Android 14 phone configuration the position advanced in PiP but the manual capture showed no pinned surface. Window metrics still matched the full landscape screen. Automatic entry on Home showed the pattern over the launcher. The updated check requires a smaller visible window for manual entry before trying to expand the same activity.
- The [earlier live provider check](https://github.com/rezamardani01/Filmex/actions/runs/52775680570) timed out on a movie and an episode. The [repeat on 357928b](https://github.com/rezamardani01/Filmex/actions/runs/52903903746/job/163784980635) reached the player on both samples. Each had three choices on one host. The last cause in Filmex was SocketTimeoutException before an HTTP status arrived. The reference configuration also timed out at zero milliseconds of playback. This check is still failing. Local playback tests verify the player and transport independently of provider reachability.

## Results after the manual PiP fix

On [the Android 14 phone](https://github.com/rezamardani01/Filmex/actions/runs/52904935985/job/163788374884), the updated player returned the display to the user orientation before entering manually. The system exposed a 599 × 337 PiP overlay on a 1080 × 1920 display. The test clicked Android’s expand control, verified progress in the same activity, then enabled automatic PiP, pressed Home and observed continued playback. The gesture navigation setting read 2. The tablet captures show three-button navigation.

All [seven device jobs](https://github.com/rezamardani01/Filmex/actions/runs/52903903786) succeeded. The [queue and regression run](https://github.com/rezamardani01/Filmex/actions/runs/52903903771) again passed 16 cases with nine opt-in tests reserved for the dedicated jobs. The [R8 and lint job](https://github.com/rezamardani01/Filmex/actions/runs/52903903751) built release APKs and the bundle. Lint recorded 178 warnings, 16 informational findings and no errors. The earlier recommendation to supply a PiP source rectangle was resolved. The fixed fullscreen orientation warning remains. OSV returned no matches for 141 resolved runtime coordinates. This scan does not establish that the app or any remote provider is free of vulnerabilities.

## Series previews and legacy transport

The unit cases cover series, selected season and episode precedence. The device fixture parses a season containing one dedicated trailer and one ordinary episode. It checks that only the episode is counted, taps the same inline preview control used by movies and requires the Media3 playback position to advance. The fixture serves local video over TLS.

The transport tests exercise the direct connect, DNS and TLS phases separately. An interceptor simulates a refused connection and a TCP timeout. Only a public HTTP input on the existing legacy domains can retry in cleartext. The test also rejects a signed query, an unrelated domain, original HTTPS, a TLS timeout and a certificate failure. These tests establish routing decisions. The [live check after this change](https://github.com/rezamardani01/Filmex/actions/runs/52940930026/job/163906673468) still timed out before an HTTP response for the film and episode on both configurations. It did not establish which media URLs qualified for retry. The [offline and transfer suite](https://github.com/rezamardani01/Filmex/actions/runs/52940930022) passed.

The [final seven jobs](https://github.com/rezamardani01/Filmex/actions/runs/52941981196) passed. In the [inline case](https://github.com/rezamardani01/Filmex/actions/runs/52941981196/job/163910196191) the test waits for Compose to mount the view before inspecting playback in the resumed activity. The earlier test sampled without advancing the Compose clock and timed out. The final change is confined to instrumentation. The app code matches the preview. The [repeat transfer suite](https://github.com/rezamardani01/Filmex/actions/runs/52941981202) passed too.

## Testing the isolated build

The [preview job](https://github.com/rezamardani01/Filmex/actions/runs/52940930005/job/163906673700) builds the universal APK under com.filmex.app.preview, reinstalls it with data retained and starts it after each install. The [artifact](https://github.com/rezamardani01/Filmex/actions/runs/52940930005/artifacts/18320266094) requires a GitHub login and is retained for 30 days. Its extracted APK is 11,374,750 bytes. The local APK and workflow log agree on the following SHA-256 digest.

```
9f69e87d049bb84db24ebffaf28d18894c215c6150caf03471b639a88b8a1a7a
```

The [unit and debug build](https://github.com/rezamardani01/Filmex/actions/runs/52940930003) uses the base app ID. Use the isolated preview above for testing alongside the stable app.

## Reproducing the checks

Use a fresh emulator for every suite. The [device workflow](.github/workflows/next-device.yml) provides the system images, fixture generation and runtime permissions. A push that changes its scripts selects all seven jobs. A manual run can select one job when the workflow is available in the repository’s default branch. The live comparison is a [separate check](.github/workflows/media-check.yml). It must reach both samples to pass.

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug -PfilmexUniversalDebug
./gradlew :app:lintRelease :app:assembleRelease
./gradlew :app:bundleRelease -PfilmexBundle
```

Do not publish test-signed builds. The [preview verification](scripts/next-device.py) installs the isolated build twice, launches it both times and prints the SHA-256 digest of the APK inside the artifact.

## Checks that still need a physical device

Use a followed show and a movie on both mobile data and Wi-Fi. Check audio and subtitles, change quality, pin, pause, expand and close the window. Verify the saved position after relaunch. Check both navigation modes, battery saver, a reboot, delayed background work and a sustained download. Review battery drain and frame timing on a low-memory device. An actual update over a stable install needs an authorized production-signed package.

See the [development report](docs/development-review.fa.md) for coverage, limitations and the visual review. Historical results below apply to earlier versions only.

# Official release v1.0.5

The [Android 14 suite](https://github.com/rezamardani01/Filmex/actions/runs/52725611245) passed all 16 tests, including queue recovery, offline playback, HTTPS media upgrades and update notifications. The [release checks](https://github.com/rezamardani01/Filmex/actions/runs/52725611466) verified the package and found no OSV matches for 140 runtime coordinates. [Emulator checks](https://github.com/rezamardani01/Filmex/actions/runs/52722927840) covered rapid tab changes, returning from the background and relaunching after a network interruption.

The [signed release run](https://github.com/rezamardani01/Filmex/actions/runs/52726782633) checked the SHA-256 of the public v1.0.0 APK and installed it on a fresh Android 14 emulator. Android accepted the signed v1.0.5 update in place. The run also checked reinstallation and exercised the app before publication. Public downloads matched the signed outputs.

[Release files and checksums](RELEASE.md) · [Update screens and test setup](docs/screenshots/updates/)

# Download queue and media transport on development

[Android 14 run](https://github.com/rezamardani01/Filmex/actions/runs/52679303081) · [Unit tests and build](https://github.com/rezamardani01/Filmex/actions/runs/52679303134) · [Source](https://github.com/rezamardani01/Filmex/commit/06fb14f)

All 12 device tests passed on API 34. On a cellular connection the Wi-Fi-only queue sent zero requests until the switch changed. The same item then downloaded. The suite also checked pause during a blocked read, range resume, cancellation of the removal dialog, confirmed deletion, offline MP4 and HLS playback, and playback through a verified HTTPS upgrade with an encoded query.

The queue screenshots show a test clip transferred from a local HTTPS server in the emulator. The test certificate is scoped to the instrumentation run. The catalogue screens use normal app navigation.

[Waiting for Wi-Fi](docs/screenshots/downloads-wifi.png) · [Downloading](docs/screenshots/downloads.png) · [Paused](docs/screenshots/downloads-paused.png) · [Removal confirmation](docs/screenshots/downloads-confirm.png)

The [separate online check](https://github.com/rezamardani01/Filmex/actions/runs/52678376800) reached both players but timed out connecting to the catalogue's movie and episode hosts before an HTTP response. Both Filmex and the CCloud player configuration reported 2002. The controlled transfer tests do not establish availability of those hosts.

# Official v1.0.0

The [main build](https://github.com/rezamardani01/Filmex/actions/runs/52546789502), [Android suite](https://github.com/rezamardani01/Filmex/actions/runs/52546789761) and [release checks](https://github.com/rezamardani01/Filmex/actions/runs/52546789484) passed. OSV returned no matches for 140 runtime coordinates. [Publication](https://github.com/rezamardani01/Filmex/actions/runs/52548349871) verified APK signatures and manifests, checked the signed AAB, installed and reinstalled the signed universal build on API 34 and compared each public download with the build output.

The owner confirmed phone playback on the corrected build. [The same-source comparison](https://github.com/rezamardani01/Filmex/actions/runs/52544836453) timed out opening the connection for both the CCloud Media3 configuration and Filmex in CI. The movie and episode each had only one host across quality choices. No HTTP response was received. This test remains unsuccessful and does not establish service availability across networks. The comparison used the CCloud player configuration, not its complete application. Play Protect and Android developer verification have not been independently confirmed.

# Bilingual titles and header preview

[Device gallery](https://github.com/rezamardani01/Filmex/actions/runs/52538980356) · [Android tests](https://github.com/rezamardani01/Filmex/actions/runs/52539602689) · [Release checks](https://github.com/rezamardani01/Filmex/actions/runs/52538980108)

CCloud read title and description separately. Its language filter excluded Persian titles. Filmex reads نام پارسی and نام پارسی سریال from the metadata above the synopsis and retains the original title in serialized ExtraFacts. Missing Persian labels fall back to the existing name. No translation service is involved. Old records need a retained description or an updated catalogue entry for recovery.

The preview uses com.filmex.app.preview with a test certificate and separate storage. It was captured on an API 34 phone emulator at 1080 × 1920, at 720 × 1280 and with a tablet-sized display. The dedicated API 36 Android TV image reported the leanback feature. The test clicked through to the movie shown at home, saved a favorite and relaunched the process before reading favorites. Long titles, physical placement under an LTR parent and missing translations were tested separately. The gallery is a visual check, not certification for TV remote navigation.

The four-swipe SwiftShader sample showed 86 slow frames out of 116 (74.14%), P95 117 ms, and 96,982 KB PSS. The previous signed capture showed 89/128 (69.53%), P95 85 ms and 104,109 KB PSS after a different navigation history. These single runs use live content and different runners. They cannot isolate the cost of the new posters or establish physical-device smoothness.

# Playback correction

The original capture tested player navigation without requiring playback progress. [The online test](https://github.com/rezamardani01/Filmex/actions/runs/52526584736) reproduced Media3 error 2007. The film and episode links used legacy HTTP hosts. The policy now permits only the two observed CDN domain families. [Retesting](https://github.com/rezamardani01/Filmex/actions/runs/52530392562) reached a socket timeout (2002) on both samples. Online playback remains unverified from this runner. A successful screen capture alone is insufficient to release.

[Seven Android 14 tests](https://github.com/rezamardani01/Filmex/actions/runs/52530528487) passed, including domain policy, offline MP4 and HLS playback and concurrent transfers. The small queue now avoids lazy slot reuse after a measurement crash. Home previews allocate posters in visual order. Full collections retain every matching title.

# Release candidate · 1.0.0 (1)

- [Signed build](https://github.com/rezamardani01/Filmex/actions/runs/52521409824) used f404531, Android 7.0 minimum, target API 36. Five APKs passed apksigner, alignment, package, native ABI, permission, debuggable and signer checks. Both universal names had identical bytes. The AAB passed jarsigner verification. Final release hashes must be generated again after tagging.
- [Device suite](https://github.com/rezamardani01/Filmex/actions/runs/52486800332) completed before the dependency constraint change. [Release checks](https://github.com/rezamardani01/Filmex/actions/runs/52489668808) passed after the upgrade to Guava 33.7.2-android. OSV returned no matches for 140 runtime coordinates. This does not cover every library license, build tool or vulnerability.
- [Earlier R8 soak](https://github.com/rezamardani01/Filmex/actions/runs/52485528817) on d288beb completed 113 cycles in 1813 seconds. Three cold starts took 610, 429 and 459 ms. Median slow frames were 43.8% for scrolling and 60.7% across tabs. Different virtual machines and online content limit comparisons. This was an emulator-signed build, not the distribution certificate.
- Hardware performance, battery use, Android TV remote input, real-device Play Protect verdict and developer registration remain unverified.

# تغییرات نامزد انتشار

[اجرای 43ab8f6](https://github.com/rezamardani01/Filmex/actions/runs/52484183391) شش آزمون روی Android 14 را گذراند. آزمون ششم حرکت افقی و حالت قفل را روی سطح لمسی Compose بررسی می‌کند. این آزمون، امضا و نصب فایل عمومی را بررسی نمی‌کند.

# کنترل کیفیت فاز چهارم

[ساخت و تست واحد](https://github.com/rezamardani01/Filmex/actions/runs/52476655802) روی 7d24b3e با Java 17 انجام شد. در سورس تست واحد ۱۶ مورد JUnit وجود دارد. کد اصلی بین این بازبینی و 8110b29 تغییری ندارد. [گزارش آزمون دستگاه](https://github.com/rezamardani01/Filmex/actions/runs/52476375578/artifacts/18125658251) مربوط به 8110b29 است.

## اجرای R8 روی شبیه‌ساز

[اجرای a54a090](https://github.com/rezamardani01/Filmex/actions/runs/52479088210) بازگشت از فیلم‌ها، سریال‌ها، ژانرها، علاقه‌ها و تنظیمات را ثبت کرد. [خروجی تصویری](https://github.com/rezamardani01/Filmex/actions/runs/52479088210/artifacts/18127916440) و [رخدادها](docs/performance/stress.jsonl) مربوط به همان اجرا هستند.

- در اجرای قبلی، انتخاب عنوان پنجره به‌جای دکمهٔ حذف می‌توانست مسیر بازگشت را تغییر بدهد. اسکریپت اکنون برچسب دقیق دکمه و حضور خانه و جستجو را قبل و بعد از ۲۴ لمس سریع بررسی می‌کند. آزمون موفق شد. نمایش مستقل تمام ۲۴ مقصد بررسی نشده است.
- پس از رفتن به پس‌زمینه و ارسال درخواست trim، برنامه با همان شناسهٔ فرایند برگشت. پاسخ به فرمان trim و مقدار آزادسازی حافظه اندازه‌گیری نشدند.
- پس از فرمان‌های غیرفعال‌سازی Wi-Fi و داده و شروع سرد، متن اکشن در ژانرها موجود بود. اجرای مجدد پس از وصل شبکه هم انجام شد. این بررسی اثبات بارگیری همهٔ ردیف‌ها یا بررسی کامل قطع اتصال نیست.
- تصاویر منوی زیرنویس و صوت، پوشش رابط کاربری می‌دهند. هماهنگی زیرنویس با گفتار و پخش موفق همهٔ کیفیت‌های سرویس خارجی هنوز به بررسی دستی نیاز دارند.

## نتیجهٔ پنج آزمون دستگاه API 34

| سناریو | معیار قبولی | نتیجه |
| --- | --- | --- |
| SnapshotTest | خواندن آرایهٔ JSON قبلی، دو ویرایش متوالی، حذف نوشتن بدون تغییر و بازخوانی از فایل | موفق |
| TrackDialogTest | تغییر تب، پیمایش ۲۰ گزینه، دسترسی به بستن و ثبت اندیس ۱۹ در Media3 | موفق |
| DownloadFlowTest / MP4 | توقف، ادامه با Range، تطبیق بایت‌ها، توقف سرور، پخش فایل و حذف | موفق |
| DownloadFlowTest / HLS | دریافت فهرست بدون حفاظت و قطعهٔ TS، توقف سرور و پیشرفت پلیر | موفق |
| ConcurrentPlaybackTest | سه بار ورود و خروج از پلیر در زمان دریافت دو فایل و تطبیق کامل هر دو فایل | موفق |

[آزمون هم‌زمانی ابتدا شکست خورد](https://github.com/rezamardani01/Filmex/actions/runs/52475628349). هنگام گروه‌بندی پویای دانلودها LazyColumn با خطای measure is called on a deactivated node متوقف شد. بعد از یکی کردن ریشه و جدا کردن نوع ردیف‌ها و حذف حرکت جای‌گذاری میان بخش‌ها، [هر پنج آزمون تمام شدند](https://github.com/rezamardani01/Filmex/actions/runs/52476375578). هیچ شرط قبولی برای عبور از آزمون کم نشد.

در هر سه ورود، هر دو فایل هنوز ناقص بودند. فاصله از فراخوانی پخش تا مشاهدهٔ موقعیت بزرگ‌تر از ۲۵۰ میلی‌ثانیه در سه نوبت ۱۶۰۳، ۱۲۱۵ و ۱۲۲۰ میلی‌ثانیه بود. این زمان شامل راه‌اندازی Activity، پخش بخشی از فایل و نمونه‌برداری تست است و زمان دقیق اولین فریم نیست. فایل‌ها روی شبیه‌ساز از الگوی ویدئویی آزمون تولید شدند. گواهی آزمایشی فقط برای localhost بود. این آزمون اتصال سرویس آنلاین را اثبات نمی‌کند.

آزمون واحد CatalogRequestsTest دو خوانندهٔ هم‌زمان را به یک درخواست وصل می‌کند، یکی را لغو می‌کند، دریافت پاسخ توسط دیگری و تعداد درخواست را می‌سنجد و پس از ۵۰۳ دریافت پاسخ تازه را بررسی می‌کند.

## ساخت‌های قبلی

# پنجرهٔ زبان و تنظیمات نمایش

[ساخت 7fcce9d](https://github.com/rezamardani01/Filmex/actions/runs/52445364976) شامل تست‌های واحد و ساخت [APK آزمایشی](https://github.com/rezamardani01/Filmex/actions/runs/52445364976/artifacts/18113346071) است. SHA-256 فایل دریافتی با خروجی ساخت مطابقت داشت.

`033fe003a45f2b74bc200b8032a12b9a17ffe2a3ebcb127e31281d1a9d5eaea5`

[سه آزمون روی Android 14](https://github.com/rezamardani01/Filmex/actions/runs/52444808519) روی 146406c اجرا شدند. در آزمون TrackDialogTest یک ترک صدا و ۲۰ ترک زیرنویس کنترل‌شده به پنجرهٔ واقعی برنامه داده شد. آزمون به تب زیرنویس رفت، تا آخر فهرست پیمایش کرد، قابل مشاهده بودن دکمهٔ بستن را بررسی کرد و پس از انتخاب آخرین زیرنویس، ثبت اندیس ۱۹ در DefaultTrackSelector و فراخوانی بستن پنجره را تأیید کرد. دو آزمون انتقال آفلاین نیز موفق بودند. تغییر بعدی برنامه صرفاً مربوط به منابع آیکون نصب بود.

# بررسی خانه و جزئیات

[ساخت 9501b9e](https://github.com/rezamardani01/Filmex/actions/runs/52441392628) شامل اجرای تست‌های واحد و ساخت [APK آزمایشی](https://github.com/rezamardani01/Filmex/actions/runs/52441392628/artifacts/18110338706) است. SHA-256 فایل APK پس از دریافت با خروجی ساخت مطابقت داشت.

`14877d96675c5f7da5c407f28a6521f562da9e6ea1dae79da3779ba2f9e4d684`

- آزمون‌های `SynopsisTextTest` جداسازی داستان فارسی، متن دارای HTML، حذف عبارت‌های پایانی دوبله و زیرنویس، مشخصات بدون داستان و متن ساده را بررسی می‌کنند.
- آزمون‌های `CatalogTest` حذف ژانرهای تکراری، سقف شش پیشنهاد، کنار گذاشتن سال‌های آینده و اولویت عنوان‌های متفاوت با اجرای قبل و ثبات ترتیب در یک نشست را بررسی می‌کنند.
- [دو آزمون آفلاین](https://github.com/rezamardani01/Filmex/actions/runs/52437349091) در بازبینی ed38b3f روی Android 14 با موفقیت اجرا شدند.

در [اجرای نهایی شبیه‌ساز](https://github.com/rezamardani01/Filmex/actions/runs/52441392599) خانه با The Curse و در اجرای بعدی با Dont Leave the Kids Alone شروع شد. ژانر فیلم، پرچم‌ها، نتیجهٔ کشور، گروه انیمیشن و انیمه، ترکیه و ردیف کیفیت دیده شدند. کنترل‌های زیر تیزر حذف شده‌اند. بازگشت از پنج تب و بررسی متن قابل مشاهده موفق بود. زمان پلیر روی صفر باقی ماند و خود ویدئوی تیزر در این گردش کار پخش نشد. ۴۱ تصویر بدون تغییر در گالری قرار گرفتند.

در [اجرای a75f1c7](https://github.com/rezamardani01/Filmex/actions/runs/52438327280) انتخاب پرچم آذربایجان به فهرستی با فیلم Dolu رسید. در دو اجرا Pure Scum و Lenore بالای خانه دیده شدند. تصویر Lenore یک عبارت اضافه دربارهٔ زیرنویس در انتهای داستان نشان داد که در 3aa7ae4 به آزمون رگرسیون افزوده شد.

# آزمون بازطراحی سینمایی

[ساخت 4611748](https://github.com/rezamardani01/Filmex/actions/runs/52433173374) شامل تست‌های واحد و یک [APK یونیورسال آزمایشی](https://github.com/rezamardani01/Filmex/actions/runs/52433173374/artifacts/18107967543) با SHA-256 برابر `30f6784455b5cf9fc7a84522640eb8f1cc53b82fb9a767061516439b7a915b5a` است.

## مشاهدهٔ رابط کاربری

در [اجرای شبیه‌ساز](https://github.com/rezamardani01/Filmex/actions/runs/52432936210)، دکمهٔ فیلمکس برای کیفیت ۴۸۰ در پنجرهٔ دانلود دیده شد. شبیه‌ساز برگشت به خانه را از هر پنج مقصد بررسی کرد. در این نمونه پخش آنلاین زمان معتبر نداد. تیزر واقعی تأیید نشد. تصویر صفحهٔ دانلودها مربوط به حالت خالی است. آزمون دادهٔ کنترل‌شده در اجرای جداگانه انجام شد.

## دانلود و پخش در حالت آفلاین

[آزمون دستگاه API 34](https://github.com/rezamardani01/Filmex/actions/runs/52433173376) با یک فایل ویدئویی الگوی تست و یک سرور HTTPS محلی اجرا شد. فایل تنها هنگام اجرای گردش کار در دارایی‌های APK تست ساخته می‌شود. در صورت اجرای محلی، ابتدا با دستور FFmpeg در [.github/workflows/offline-test.yml](.github/workflows/offline-test.yml) فایل pattern.mp4 را در app/src/androidTest/assets بسازید.

[آزمون](app/src/androidTest/java/com/filmex/app/DownloadFlowTest.kt) از منوی انتخاب کیفیت مشترک شروع می‌شود. سپس گزینهٔ فیلمکس، ورود به صف، مکث، ادامه با درخواست بازه‌ای، یکسانی همهٔ بایت‌ها، توقف سرور، باز شدن نشانی محلی در پلیر فیلمکس، عبور موقعیت پخش از ۲۵۰ میلی‌ثانیه و حذف فایل را بررسی می‌کند. کنترل‌های انتخاب کیفیت، صف و پلیر واقعی هستند. این سناریو دسترسی سرورهای کاتالوگ، مجوز محتوای خاص، توقف در اثر قطع اینترنت، محدودیت سازندگان گوشی، نمایش اعلان و تلاش مجدد روی خطای سرور را اثبات نمی‌کند.

دو تست در اجرای نهایی روی Android 14 موفق شدند. سناریوی دوم فهرست HLS بدون حفاظت و یک قطعهٔ MPEG-TS را از سرور محلی گرفت و پس از خاموش شدن آن، پیشرفت زمان پلیر را بررسی کرد. برای اجرای محلی، دستور دوم FFmpeg برای تولید fragment.ts را هم اجرا کنید. در آزمون‌های واحد، فهرست زنده، کلید رمزگذاری، میزبان متفاوت و بازه‌های بایتی رد می‌شوند.

در اجرای اول، تأیید پخش با پخش‌کنندهٔ موازی به پایان زمان رسید. در نسخهٔ موفق موقعیت پخش از Media3 خود برنامه خوانده شد.

---

# فاز سوم

- [آزمون شبیه‌ساز Android 14](https://github.com/rezamardani01/Filmex/actions/runs/52353380099) روی ba348cb به پایان رسید. اسکریپت تب‌های فیلم، سریال، ژانر، علاقه‌ها و تنظیمات را یکی‌یکی باز کرد، به خانه برگشت و وجود جستجو را بررسی کرد. این آزمون، پشتهٔ تو در تو یا کنترل تلویزیون را پوشش نمی‌دهد.
- [ساخت یونیورسال و آزمون‌های واحد](https://github.com/rezamardani01/Filmex/actions/runs/52353900442) روی 3ee3c8c موفق بود. موقعیت نوار زمان در سه عرض، رد بازهٔ ناسازگار HTTP و فیلتر نوع و ژانر در MediaRulesTest بررسی شدند. SHA-256 فایل داخل [بستهٔ آزمایشی](https://github.com/rezamardani01/Filmex/actions/runs/52353900442/artifacts/18074527337) برابر `e0c76a602f73435f76fdabc1e70abd518f1f02d022dbb4bd2186fd62a345a566` است.
- برای آزمون کامل دانلود باید یک نشانی مجاز HTTPS با حجم و اعتبارسنج مشخص در دسترس باشد. توقف، تغییر شبکه، راه‌اندازی دوباره، مقایسهٔ فایل نهایی، پخش در حالت پرواز و حذف فایل نیازمند آزمون عملی‌اند. پخش واقعی پیش‌نمایش، جابه‌جایی زمان روی ویدئوی فعال، عملکرد تبلت و TV و اندازه‌گیری حافظه و افت فریم نیز تأیید نشده‌اند.

---

# گزارش آزمون فیلمکس

## ساخت و تست واحد

[اجرای موفق 1e18e58](https://github.com/rezamardani01/Filmex/actions/runs/52350702228) شامل آزمون‌های زبان، فیلتر نتایج و نقطهٔ ادامهٔ تماشا و ساخت یک APK آزمایشی عمومی برای معماری‌های پشتیبانی‌شده است.

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug -PfilmexUniversalDebug
```

SHA-256 فایل APK داخل [بستهٔ همین اجرا](https://github.com/rezamardani01/Filmex/actions/runs/52350702228/artifacts/18073655964) برابر `86239edb68cea7bc010792164f2afe332d03a80473ef23c3005c933b8612ee4f` است.

## بررسی تصویری

در [اجرای Android 14 روی 8abbdbb](https://github.com/rezamardani01/Filmex/actions/runs/52306850382) ورود خودکار، خانه، مرور محتوا، جزئیات، فصل‌ها، جستجو، فیلتر، علاقه‌مندی‌ها، تنظیمات و کنترل‌های صدا و نور بررسی شدند. [گالری](README.md) شامل ۲۰ فایل اصلی است. تغییرات بعدی پلیر و کارت قسمت‌ها در این اجرا پوشش داده نشده‌اند.

## موارد باز پیش از انتشار

- با منبع قابل پخش، مدت ویدئو را بررسی کنید. پس از ده ثانیه خارج شوید، برنامه را دوباره باز کنید و زمان ادامه را با موقعیت قبلی مقایسه کنید. پس از ۹۵ درصد، رکورد باید حذف شود. در اجرای ثبت‌شده مدت دریافت نشد.
- هنگام پخش، حفظ زمان پس از تغییر کیفیت، زیرنویس و صدا، قفل کنترل‌ها و انتقال به قسمت بعدی را بررسی کنید.
- روی گوشی ضعیف و تلویزیون، اسکرول، مصرف حافظه، دسترسی با کنترل و برگشت از پلیر را آزمایش کنید. اندازه‌گیری سخت‌افزاری انجام نشده است.
