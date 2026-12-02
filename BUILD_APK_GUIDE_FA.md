# راهنمای ساخت APK و انتشار HESABY در GitHub

## ساخت APK با GitHub Actions

1. در GitHub یک مخزن جدید به نام `HESABY` بسازید.
2. فایل ZIP پروژه را روی لپ‌تاپ دانلود و Extract کنید.
3. پوشه داخل آن به نام `HESABY` را با GitHub Desktop به مخزن تازه اضافه کنید و Commit و Push بزنید.
4. در صفحه مخزن، تب **Actions** را باز کنید.
5. گردش‌کار **Android APK Build** را انتخاب و روی **Run workflow** بزنید؛ اگر بعد از Push اجرا نشده باشد.
6. پس از پایان موفق، وارد اجرای Workflow شوید و از قسمت **Artifacts** فایل `HESABY-debug-apk` را دانلود کنید.
7. ZIP مربوط به Artifact را باز کنید؛ داخل آن `app-debug.apk` قرار دارد.

> نکته: از نسخه 1.1.0 فایل‌های Gradle Wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/*`) داخل مخزن هستند و Workflow از همان استفاده می‌کند؛ نیازی به نصب جداگانه Gradle نیست.

## ساخت APK از Android Studio

1. Android Studio را نصب کنید.
2. SDK Platform 35 و JDK 17 را نصب/انتخاب کنید.
3. پوشه پروژه را Open کنید و صبر کنید Gradle Sync کامل شود.
4. از منوی **Build > Build APK(s)** استفاده کنید.
5. APK در مسیر `app/build/outputs/apk/debug/app-debug.apk` ساخته می‌شود.

## ساخت APK با خط فرمان

با JDK 17 و Android SDK نصب‌شده:

```bash
./gradlew assembleDebug        # لینوکس / مک
gradlew.bat assembleDebug      # ویندوز
```

خروجی: `app/build/outputs/apk/debug/app-debug.apk`

## ساخت Release از طریق Tag

بعد از Push کردن پروژه:

```bash
git tag v1.1.0
git push origin v1.1.0
```

GitHub Actions فایل APK دیباگ را در Release همان Tag منتشر می‌کند. این APK برای آزمایش و نصب مناسب است؛ برای انتشار رسمی در فروشگاه‌ها بهتر است نسخه Release را با کلید امضای اختصاصی خودتان امضا کنید و کلید را داخل مخزن عمومی قرار ندهید.

