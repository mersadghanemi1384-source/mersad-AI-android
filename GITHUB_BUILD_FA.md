# ساخت APK با GitHub Actions (بدون Android Studio)

1. در GitHub یک مخزن جدید بساز؛ نام پیشنهادی `MersadAI-Android`.
2. برای کد خصوصی، گزینه **Private** را انتخاب کن.
3. فایل `MersadAI_Android_Source.zip` را روی گوشی از حالت فشرده خارج کن.
4. محتویات داخل پوشه `MersadAI` را (نه خود پوشه‌ی مادر) در مخزن جدید آپلود کن؛ ساختار ریشه باید شامل `settings.gradle.kts` و پوشه `app` باشد.
5. پوشه و فایل `.github/workflows/android-build.yml` را هم آپلود کن. اگر آپلودگر موبایل فایل‌های نقطه‌ای را نشان نمی‌دهد، از منوی Add file > Create new file نام مسیر را دقیقاً وارد کن:
   `.github/workflows/android-build.yml`
   و محتوای فایل را از همین پروژه کپی کن.
6. وارد تب **Actions** شو و workflow با نام **Build Mersad AI APK** را انتخاب کن.
7. روی **Run workflow** بزن.
8. اگر Build موفق شد، پایین همان اجرا در بخش **Artifacts** فایل `MersadAI-debug-apk` را دانلود کن، ZIP را باز کن و APK را نصب کن.

نکته‌ها:
- اولین اجرا ممکن است چند دقیقه طول بکشد.
- برای نصب APK دانلودشده، اجازه نصب از این منبع را در Android فعال کن.
- این workflow نسخه debug می‌سازد، نه نسخه امضاشده برای انتشار عمومی.
- اگر Build قرمز/ناموفق شد، متن خطا را از بخش Build debug APK بفرست تا اصلاح شود.
