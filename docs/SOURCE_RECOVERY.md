# یادداشت‌های بازیابی سورس از APK

## مشخصات APK که پیش‌تر در محیط بازیابی بررسی شده بود

- نام فایل: `0.0.0-sgined.apk`
- حجم: 59,034,451 بایت
- SHA-256: `2c8b2f3018c2a98330b30b779ae696fe39127046929102139813b57c326ad5e5`
- شناسهٔ برنامه: `dev.servers.app`
- نسخهٔ گزارش‌شده در Manifest: `0.0.0`، کد نسخه 0
- compile SDK گزارش‌شده: 35
- target SDK گزارش‌شده: 34
- minimum SDK گزارش‌شده: 28

## بخش‌های کد گزارش‌شده در خروجی JADX

- `MainActivity.java`
- `ServerRuntimeService.java`
- `ServerRepository.java`
- `RuntimeInstaller.java`
- `PackInstaller.java`
- `ShizukuProcessManager.java`
- `ShizukuProcessUserService.java`
- `IRemoteProcessBridge.java`
- `AppStorage.java`
- `AppLocalizer.java`
- `ServerWizardLocalizer.java`

همچنین وجود کتابخانه‌های بومی PRoot برای ARM64 و یک آرشیو runtime مخصوص ARM64 گزارش شده است.

## محدودیت‌های مهم

این اطلاعات فقط گزارش بازیابی هستند و به معنی تحویل سورس کامل نیستند. خروجی JADX ممکن است شامل کلاس‌های مصنوعی، آثار دیکامپایل، فایل‌های پروژهٔ مفقود و کدهای غیرقابل‌کامپایل باشد. اختلاف مقدار نسخهٔ Manifest و BuildConfig نیز هنوز باید با خود APK تطبیق داده شود.

پوشه‌های کامل `sources/` و `resources/` در حال حاضر در این مخزن ثبت نشده‌اند. تا زمان افزودن این فایل‌ها، بازسازی تنظیمات Gradle و تأیید ساخت موفق، پروژه را آمادهٔ ساخت معرفی نکنید.

## اطلاعات امضا

اطلاعات امضای APK و اعتبارنامه‌ها عمداً در این مخزن قرار داده نمی‌شوند. هیچ keystore، کلید خصوصی، رمز عبور یا توکن دسترسی را به مخزن عمومی اضافه نکنید.
