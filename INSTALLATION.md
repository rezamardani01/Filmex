# نصب و به‌روزرسانی | Install and update

اندروید ۷ به بالا لازم است. از [صفحهٔ انتشار](https://github.com/rezamardani01/Filmex/releases) نسخهٔ رسمی را انتخاب کنید. اگر معماری گوشی را نمی‌دانید فایل یونیورسال را بگیرید. فایل AAB مستقیماً نصب نمی‌شود. تا پیش از انتشار رسمی، فایل آزمایشی جایگزین نسخهٔ رسمی نیست.

| Device | APK |
|---|---|
| Unknown or mixed | universal |
| Modern ARM phone | arm64-v8a |
| Older 32-bit ARM | armeabi-v7a |
| Intel / emulator | x86_64 or x86 |

Android 7.0 or later is required. Compare the APK digest with SHA256SUMS.txt from the same release using `Get-FileHash .\Filmex-universal.apk -Algorithm SHA256` or `sha256sum Filmex-universal.apk`. Compare the signing certificate with [SIGNING.md](SIGNING.md). Stop if either check fails. Open the APK and follow Android installation prompts. Keep Play Protect enabled. If it reports harm, stop and report the version privately.

برای ارتقا نسخهٔ جدیدتر با همان امضا را روی برنامه نصب کنید. امضای آزمایشی با امضای رسمی تفاوت دارد. حذف برنامه ممکن است علاقه‌ها و دانلودها را پاک کند. پیش از هر حذف، از داده‌های لازم نسخهٔ پشتیبان بگیرید. اگر Play Protect برنامه را مضر تشخیص داد نصب را متوقف کنید.

Updates must retain the package and signer. Test builds may require a separate device. Back up data before any uninstall.
