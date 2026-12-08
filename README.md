# F-droid.apk — پروژهٔ مدیریت سرور اندروید

> **نام برنامه موقت است و در یک به‌روزرسانی آینده تغییر خواهد کرد.**

این مخزن برای بازسازی، توسعه و انتشار نسخه‌های اولیهٔ یک برنامهٔ اندرویدی با شناسهٔ بستهٔ فعلی `dev.servers.app` ایجاد شده است. هدف پروژه، فراهم‌کردن ابزارهایی برای اجرای محیط لینوکس و مدیریت سرویس‌های سرور روی اندروید است.

## وضعیت پروژه

پروژه در مرحلهٔ بازسازی و تکمیل قرار دارد. نسخه‌های اولیه هنوز نسخهٔ نهایی نیستند؛ ممکن است بعضی قابلیت‌ها ناقص، آزمایشی یا ناپایدار باشند و برخی بخش‌ها به اصلاح، تکمیل و آزمون بیشتری نیاز داشته باشند.

این نواقص بخشی از وضعیت اولیهٔ پروژه هستند و پنهان نشده‌اند. **هدف توسعه این است که مشکلات شناسایی‌شده و قابلیت‌های ناقص، با به‌روزرسانی‌های بعدی به‌تدریج برطرف و تکمیل شوند.** پایداری، سازگاری با نسخه‌های مختلف اندروید، تجربهٔ کاربری و مدیریت خطا نیز در مسیر توسعه بهبود پیدا می‌کنند.

## تغییر نام برنامه

نام فعلی برنامه موقتی است. با آماده‌شدن یکی از نسخه‌های آینده، نام برنامه تغییر خواهد کرد و نام نهایی در یادداشت انتشار همان نسخه اعلام می‌شود.

## کد منبع و بازسازی

کدهایی که با ابزارهایی مانند JADX از APK استخراج می‌شوند، خروجی decompile هستند و لزوماً همان سورس اصلی پروژه نیستند. ممکن است برای ساخت مجدد به بازسازی ساختار Gradle، بازیابی وابستگی‌ها، اصلاح کد و بررسی دارایی‌های همراه نیاز باشد.

**وضعیت فعلی مخزن:** مستندات پروژه ثبت شده‌اند، اما آرشیو کامل سورس بازسازی‌شده در فایل‌های قابل‌دسترسی این نشست موجود نیست؛ بنابراین هنوز کد برنامه در این مخزن بارگذاری نشده است. برای جلوگیری از انتشار کد ساختگی یا ناقص به‌عنوان سورس واقعی، فقط پس از در دسترس بودن و بررسی فایل‌های واقعی پروژه، آن‌ها اضافه خواهند شد.

- [وضعیت بازسازی سورس](docs/SOURCE_STATUS.md)
- [نقشهٔ راه توسعه](docs/ROADMAP.md)

## گزارش مشکل

برای گزارش ایراد، نسخهٔ برنامه، نسخهٔ اندروید، مدل دستگاه و مراحل بازتولید مشکل را در بخش [Issues](../../issues) بنویسید. لطفاً رمز عبور، توکن، کلید خصوصی یا فایل keystore را در Issue یا مخزن عمومی منتشر نکنید.

## وضعیت F-Droid

این مخزن به‌معنی انتشار یا تأیید برنامه در مخزن رسمی F-Droid نیست. برای اقدام در این زمینه، ابتدا باید سورس کامل و قابل‌ساخت، مجوز انتشار، وابستگی‌ها و فرایند ساخت قابل‌بررسی آماده شوند.

---

## English

This repository tracks the reconstruction and development of an Android server-management application. The current package ID is `dev.servers.app`. The app's current name is temporary and **will change in a future update**.

The first versions are incomplete and experimental. Some features may be unfinished or unstable. The project aims to address known gaps incrementally through future updates and improve compatibility, reliability, error handling, and usability.

The available JADX output is decompiled material, not necessarily the original project source. **The complete reconstructed source archive is not currently available in this session, so application source files have not yet been committed here.** Real source files will be added after they are available and reviewed; placeholder code will not be presented as the actual application source.

This repository is not an official F-Droid listing. A complete buildable source tree, suitable licensing, dependency review, and a verifiable build process are required before submission.
