# Auth و DMS — موجودی سورس و مرز اتصال Growth Path

مبنا: `video-identity-verification-main.zip` ارسالی کاربر. فقط `Auth/` و `DMS/` وارد Workspace شدند؛ ماژول `workflow/`، پیکربندی استقرار KYC و Skillهای اختصاصی آن وارد نشده‌اند. این سند قراردادهای **مشاهده‌شده در سورس** را از قابلیت‌های پیشنهادی جدا می‌کند. هیچ درخواست واقعی به سرویس بیرونی اجرا نشده است.

## ساختار و اجرا

| پروژه Maven | Java | Spring Boot | پورت برای اجرای محلی هم‌زمان |
|---|---|---|---|
| `GrowPathService/pom.xml` | 25 | 4.2.0 | 8080 |
| `Auth/pom.xml` | 25 | 4.1.2 (نسخه ارسالی) | 8082 (override؛ پیش‌فرض سورس 8080) |
| `DMS/pom.xml` | 25 | 4.1.2 (نسخه ارسالی) | 8081 |

پروژه‌ها سه فرایند مستقل‌اند، نه dependency یکدیگر. ماژول وب در `GrowPathService/` مستقل از دو سرویس دیگر است. `GrowPathMedia.code-workspace` یا import جداگانه هر سه POM در IntelliJ. استفاده از H2 برای بررسی محلی اختیاری است؛ PostgreSQL در سورس اصلی حفظ شده است. رمزها باید از محیط تأمین شوند، نه از مخزن. پوشه‌های داده و لاگ نباید وارد Git شوند.

## Auth: قرارداد واقعی

منابع: `Auth/.../web/AuthApiController.java`, `config/AuthSecurityConfiguration.java`, `domain/UserEntity.java`, `service/RegistrationService.java`, `config/AdminBootstrap.java`.

| مسیر واقعی | توضیح |
|---|---|
| `GET /api/v1/auth/csrf` | دریافت نام هدر و توکن CSRF متصل به نشست |
| `POST /api/v1/auth/registrations` | JSON شامل email/password؛ CSRF لازم؛ فقط ROLE_USER |
| `GET /api/v1/auth/me` | هویت نشست احراز شده؛ id، email و roles |
| `POST /login`, `POST /logout` | form login/logout مبتنی بر نشست و CSRF؛ login فعلاً به مسیر KYC redirect می‌کند |

`ROLE_USER` و `ROLE_ADMIN` نقش‌های واقعی موجودند. `AdminBootstrap` فقط در صورت تنظیم صریح و نبود مدیر، حساب مدیر اولیه می‌سازد. مسیرهای مدیریتی `/api/v1/auth/admin/**` در security محدود به ADMIN هستند؛ API فهرست، ایجاد/ویرایش و وضعیت حساب عمومی در این سورس وجود ندارد. APIهای KYC به مدیریت کاربران Growth Path مربوط نیستند.

در این تحویل: `UserEntity` سه ستون اختیاری `first_name`, `last_name`, `mobile_number` و متد `updateProfile` دارد. V7 برای PostgreSQL و H2 اضافه شده؛ migrationهای قبلی، login/registration API و جریان KYC دست‌نخورده هستند. اختیاری بودن ستون‌ها برای سازگاری حساب‌های قدیمی است. هنوز ورود این اطلاعات از API یا فرم ثبت‌نام Auth و خواندن آن‌ها از `/me` توسعه داده نشده است.

### نیازهای واقعی قبل از اتصال کاربران

- ثبت‌نام عادی فقط از مسیر عمومی Auth، نه از پنل Growth Path.
- ایجاد حساب مدیریتی فقط برای مدیر یا عضو پنل، بدون ثبت‌نام عادی از این مسیر. مفهوم `PANEL_USER` در UI آزمایشی نقش Auth نیست؛ لازم است نقش واقعی (مثلاً ROLE_PANEL_USER) و دقیقاً مجوزهای آن تعیین و سپس migration/security/DTO/tests طراحی شود. هیچ مجوز واقعی یا نقش اضافه‌ای فعلاً به Auth داده نشده است.
- APIهای list/detail/createStaff/updateProfile/updateRole/changeEnabled در Auth باید طراحی شوند؛ نام‌ها صرفاً عملیات پیشنهادی‌اند، نه endpoint موجود. جریان ایجاد رمز اولیه یا دعوت امن باید تعیین شود؛ رمز در Growth Path ذخیره نمی‌شود.
- حفاظت در برابر self-disable/last-admin removal، privilege escalation، حساب غیرفعال با نشست معتبر قدیمی، CSRF و مجوز سمت سرور ضروری است. کنترل JS فعلی صرفاً نمونه تجربه کاربری است.
- Auth پس از تطبیق KYC توسط کاربر و توافق قرارداد جدید از طریق HTTP در Backend مصرف خواهد شد. انتقال امن Session و CSRF، تفکیک cookieها و خطاهای upstream باید آزمایش شوند.

## DMS: قرارداد واقعی

منابع: `DMS/.../api/DmsFileController.java`, `config/DmsSecurityConfiguration.java`, `config/DmsSecurityProperties.java`, `config/DmsAccessPolicy.java`, `application.yml`.

| Method | مسیر واقعی | ورودی / خروجی |
|---|---|---|
| POST | `/api/v1/dms/files` | multipart: subsystem, ownerType, ownerReference, file؛ 201 + metadata |
| GET | `/api/v1/dms/files` | subsystem + ownerType + ownerReference اجباری؛ status اختیاری، page و size؛ فهرست صفحه‌بندی شده |
| GET | `/api/v1/dms/files/{id}` | metadata، UUID |
| GET | `/api/v1/dms/files/{id}/content` | بایت فایل فعال، attachment و Content-Type واقعی |
| DELETE | `/api/v1/dms/files/{id}` | حذف منطقی |
| POST | `/api/v1/dms/files/{id}/purge` | حذف فیزیکی فایل قبلاً حذف منطقی‌شده؛ متادیتا برای Audit باقی می‌ماند |

HTTP Basic برای DMS؛ حساب `AUTH_SERVICE` محدود به AUTH/USER است. `service-clients` برای کلاینت مستقل با scope تعریف شده است. هنگام اتصال، یک client محدود به GROWTH_PATH و نوع مالک لازم تعریف شود؛ نمونه زیر **پیشنهادی و غیر فعال** است، نه تنظیم جاری:

```yaml
dms:
  security:
    service-clients:
      growth-path:
        username: growth-path-service
        password: ${GROWTH_PATH_DMS_PASSWORD}
        allowed-subsystems: [GROWTH_PATH]
        allowed-owner-types: [SYSTEM]
        allow-metadata-read: true
        allow-delete: false
        allow-purge: false
```

مالک ثابت سازمانی `SYSTEM-*` برای رسانه‌های عمومی بررسی شود؛ پوشه‌بندی یا متادیتای اضافه بدون نیاز واقعی افزوده نشود. محدودیت واقعی پیش‌فرض DMS: 50MB و PDF/PNG/JPEG/MP4/WEBM. UI آزمایشی قبلی 500 MiB و WebP دارد؛ پیش از فعال شدن upload واقعی باید همسان شوند. گالری عمومی از متادیتا و دریافت محتوای همین API استفاده می‌کند. برای اجرای واقعی، اعتبارنامه و محدودهٔ فایل‌ها در محیط استقرار تعیین می‌شوند.

<a id="growthpath-dms-publication"></a>
### بررسی ویدئو پیش از انتشار و تحویل فایل عمومی

`ContentPublicationService` برای انتشار یک ویدئوی ذخیره‌شده از `GET /api/v1/dms/files/{id}` استفاده می‌کند. پاسخ باید همان UUID، مالکیت منطبق با پیکربندی، وضعیت `ACTIVE`، نوع `video/mp4` و حجم مثبت داشته باشد. خطای DMS مانع انتشار می‌شود و متن پاسخ خطای سرویس به فراخواننده منتقل نمی‌شود.

برای فعال‌کردن این بررسی، مقدارهای واقعی کلاینت و محدوده مصوب را در محیط Growth Path تنظیم کنید.

| متغیر محیطی | مقدار |
| --- | --- |
| `GROWTHPATH_DMS_BASE_URL` | نشانی HTTPS سرویس، یا HTTP روی loopback برای اجرای محلی |
| `GROWTHPATH_DMS_USERNAME` و `GROWTHPATH_DMS_PASSWORD` | اعتبارنامهٔ کلاینت DMS با دسترسی خواندن متادیتا و دریافت فایل در محدودهٔ مصوب |
| `GROWTHPATH_DMS_SUBSYSTEM`، `GROWTHPATH_DMS_OWNER_TYPE` و `GROWTHPATH_DMS_OWNER_REFERENCE` | محدوده و مالک مورد انتظار از قرارداد DMS |

گالری `/media` فایل را با شناسهٔ محتوای Growth Path درخواست می‌کند. `GET /media/{id}/video` و `GET /media/{id}/cover` فقط برای محتوای `VIDEO` در وضعیت `PUBLISHED` عمل می‌کنند. قبل از دانلود، Growth Path شناسه، وضعیت `ACTIVE`، محدودهٔ مالکیت، اندازه و نوع فایل را با متادیتای DMS تطبیق می‌دهد. نوع‌های مجاز `video/mp4` برای پخش و `image/png` و `image/jpeg` برای کاور هستند. بایت‌ها از مسیر `GET /api/v1/dms/files/{id}/content` به‌صورت جریانی منتقل می‌شوند. UUID فایل و اعتبارنامهٔ DMS داخل سرور می‌مانند.

درخواست تک‌بازهٔ ویدئو پس از اعتبارسنجی برای DMS ارسال می‌شود. پاسخ جزئی معتبر با `206`، بازهٔ نامعتبر یا چندبازه با `416`، فایل ناموجود یا غیرمجاز با `404` و خطای ارتباط یا پاسخ غیرمنتظرهٔ DMS پیش از شروع تحویل با `502` پاسخ می‌گیرد. اگر DMS فایل کامل را برای درخواست بازه بفرستد، برنامه همان فایل کامل را با `200` برمی‌گرداند. حالت ناموفق کاور در مرورگر به تصویر پیش‌فرض برمی‌گردد.

کلاینت محدود DMS برای این گالری به `allow-metadata-read: true` و محدودهٔ درست نیاز دارد. DMS در قرارداد فعلی برای کلاینت‌های دارای scope، بارگذاری و دانلود را مجاز می‌داند. گالری از عملیات خواندن استفاده می‌کند. کتابخانهٔ متصل از `GET /api/v1/dms/files` برای صفحه‌های متادیتای فعال در محدودهٔ تنظیم‌شده و از `POST /api/v1/dms/files` برای ارسال multipart استفاده می‌کند. حالت متصل با `GROWTHPATH_ADMIN_MEDIA_ENABLED=true` فعال می‌شود. `GROWTHPATH_AUTH_BASE_URL` نشانی ثابت Auth از دید backend است. مرورگر برای دریافت نشست Auth باید صفحهٔ ورود آن را روی همان hostname پنل باز کند. Growth Path فقط کوکی Auth را به `GET /api/v1/auth/me` می‌فرستد، `ROLE_ADMIN` را بررسی می‌کند و برای درخواست‌های تغییردهنده توکن CSRF مستقل می‌خواهد.
