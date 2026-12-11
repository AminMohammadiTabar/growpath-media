# یادداشت معماری اولیه Growth Path

## تصمیم‌های فعلی

- یک اپلیکیشن Spring Boot MVC برای وب‌سایت و قابلیت‌های آینده.
- Java 25 و Spring Boot 4.2.0.
- Mustache برای رندر سمت سرور.
- پنج صفحه عمومی در این مرحله.
- Auth Service و Document Management Service به‌صورت سرویس‌های مستقل و از طریق API مصرف خواهند شد؛ سورس و قراردادهای موجود در `external-services.md` بررسی شده‌اند؛ اتصال زنده هنوز انجام نشده.
- فعلاً دیتابیس و اتصال سرویس‌ها خارج از محدوده‌اند؛ داشبورد، مدیریت اخبار و مقالات، ویدئوها و کتابخانه رسانه فقط به‌صورت نمونه محلی پیاده‌سازی شده‌اند.

## مسیرهای عمومی

- `GET /`
- `GET /services`
- `GET /articles`
- `GET /media`
- `GET /contact`

## قرارداد فعلی صفحات

`PageController` مسئول انتخاب قالب، عنوان صفحه، توضیحات متا و وضعیت آیتم فعال منو است. محتوا در قالب‌های Mustache فعلی عمدتاً ایستا است و در فاز بعدی می‌تواند از مدل‌های دیتابیس تغذیه شود.

### Admin articles — Hybrid UI prototype

The shared admin sidebar and header are reused. The article list, editor and preview are independent Mustache views; confirmation and category dialogs remain in the list. An isolated HTTP-session demo is intentionally temporary, with no database or Auth/DMS integration. Do not deploy the unsecured prototype publicly. Later implementation will replace demo data with actual content services and enforce authorization and CSRF protection.

## مرحله UI مدیریت ویدئو (Hybrid)

`AdminVideosController` فقط مدل نمایشی و عملیات موقت Session را نگه می‌دارد. مسیرهای `GET /admin/videos`, `/create`, `/{id}/edit`, `/{id}/preview` و `POST /save`, `/{id}/action`, `/categories` (همگی زیر `/admin/videos`) تعریف شده‌اند. کتابخانه رسانه آزمایشی از فایل‌های ثابت allowlisted استفاده می‌کند و پیش‌نمایش محلی بایت فایل را به Backend نمی‌فرستد. Media Picker Partial برای توسعه بعدی قابل استفاده است؛ قرارداد DMS، مالکیت فایل، پخش مجاز و ذخیره پایدار هنوز باید پس از بررسی سرویس موجود نهایی شوند. این مرحله Service یا دیتابیس مستقل جدید ایجاد نمی‌کند.


## مرحله UI کتابخانه رسانه

`AdminMediaController` فقط مدل نمایشی `GET /admin/media` را آماده می‌کند. `DemoMediaCatalog` یک فهرست ثابت، immutable و مشترک با `AdminVideosController` است؛ شناسه و نوع رسانه برای انتخاب فایل کنترل می‌شوند. داده جدید، جدول، API بیرونی یا ذخیره‌ساز جدید ایجاد نشده است. گروه‌ها صرفاً فیلتر نوع هستند. پنجره بارگذاری تنها صف محلی مرورگر را اعتبارسنجی می‌کند و فاقد عملیات POST و پشتیبانی انتقال واقعی است. پس از بررسی قرارداد DMS، فهرست نمونه با داده واقعی جایگزین و امنیت سمت سرور و انتقال فایل پیاده‌سازی می‌شوند؛ پوشه‌بندی، تغییر متادیتا، حذف و عملیات دسته‌ای فقط در صورت ضرورت و پشتیبانی سرویس.

## اصلاح محدوده فاز اول

- `ConsultationType` یک Enum ثابت برای شش خدمت است و `PageController` همان فهرست را به قالب‌های خانه، خدمات و تماس می‌دهد؛ هیچ Service یا Repository جدید برای خدمات تعریف نشده است.
- فرم تماس برای پیام عمومی است؛ ثبت واقعی و مدیریت پیام با `ContactService` داخلی در مرحله Backend و صفحه موجود `/admin/contacts` با داده‌های فرضی. پیام‌ها خصوصی هستند. هنوز POST واقعی یا مدل داده اضافه نشده است.
- داشبورد نمونه چهار شاخص و نمودار وضعیت دیدگاه‌ها و بازدید ۳۰ روز دارد. اطلاعات اخیر پیام‌ها، دیدگاه‌ها و فعالیت‌ها نمونه‌اند. استخراج فعالیت‌ها از auditing در زمان توسعه داده انجام می‌شود.
- مدیریت داینامیک خدمات، درخواست‌های مشاوره و رزرو نوبت به‌صورت یک مرحله در فاز دوم باقی می‌مانند. هیچ API یا اپلیکیشن مستقل جدید برای این قابلیت‌ها ایجاد نشده است.

## Comment moderation and sidebar update
The shared admin shell paints the entire sidebar column; sticky navigation fills the viewport. Comment moderation is a tab-local UI prototype, not a new service or database.


## Contact inbox prototype
`AdminContactsController` renders a single Mustache view. Shared CSS/JS and sidebar remain intact. `admin-contacts.js` manages only fictional records and stores only status/note edits in tab-local storage; dashboard consumes the same fixture state. No real form submission, mutation endpoint, database, new service, or external API is introduced. Real ContactService, authorization, privacy, server validation and CSRF are deferred to the backend stage.

## ورود Auth/DMS و مدیریت کاربران
Growth Path در `GrowPathService/` همچنان یک Monolith است. `Auth/` و `DMS/` دو پروژه مستقل Maven ارسالی (4.1.2/Java 25) هستند؛ هیچ dependency یا دسترسی مستقیم دیتابیس بین پروژه‌ها اضافه نشده. فیلدهای پروفایل اختیاری Auth با V7 در PostgreSQL و H2 اضافه شدند؛ KYC و Security موجود بدون تغییر. مسیر `/admin/users` و Modal فقط داده فرضی نشست را مدیریت می‌کنند. مدیر و عضو پنل دو گزینه مجاز ایجاد نمونه هستند، نه کاربر عادی. ROLE_PANEL_USER هنوز قرارداد یا مجوز واقعی ندارد. رابط DMS و حساب‌ها در مرحله اتصال طبق `external-services.md` پیاده می‌شوند.


## Shared Persian UI guidance
The Growth Path public and admin head partials load a single local CSS/JS tooltip component; event delegation covers dynamic controls and native dialogs without adding services or dependencies. The visible Persian product name is مسیر رشد and English display spelling is Growthpath. The independently imported Auth views receive native Persian `title` hints only; no auth security policy or DMS behavior changes.


## Website settings UI — prototype boundary

`AdminSettingsController` exposes a GET-only Mustache view at `/admin/settings`. It does not own persistent settings or file storage. The four UI groups are general visual assets/colors, contact information, social profile URLs, and optional contact-message email notification. Non-file values are retained only in the current browser session; selected image files are previewed locally.

The later backend may introduce a small `SiteSettingsService` only after defining the persistence model and validation rules. Logo/favicon/banner file references must use the existing DMS API after contract review. Email delivery must use an approved server-side provider/secret configuration; SMTP credentials are never collected in the browser. Do not introduce SEO, domain, language, site-name/title, short-description or advanced configuration fields into this page without a new product decision.

## ساختار مصوب GrowPathMedia

ریشه فقط Workspace و مستندات و تست‌های مشترک است؛ سه پروژه Maven مستقل و هم‌سطح `Auth/`، `DMS/` و `GrowPathService/` هرکدام سورس، POM و تست Java خود را دارند. هیچ POM تجمیعی یا وابستگی Java بین پروژه‌ها اضافه نشده است. نام package و artifactId و قرارداد HTTP موجود ثابت‌اند.

## ساختار پکیج GrowPathService

| پکیج | مسئولیت |
| --- | --- |
| `controller` و `controller.admin` | مسیرهای عمومی و مدیریت، نگاشت ورودی HTTP و آماده‌سازی مدل Mustache |
| `dto.request` و `dto.response` | داده درخواست و نتیجه سرویس یا پاسخ قرارداد DMS در فایل‌های مستقل |
| `service` | منطق موارد کاربرد، اعتبارسنجی تماس، جست‌وجو و انتشار |
| `repository` | کوئری و دسترسی به داده از طریق Spring Data |
| `domain.entity` و `domain.type` | مدل‌های JPA و انواع مشترک دامنه، از جمله فهرست ثابت خدمات |
| `config` | تنظیمات متصل به محیط، از جمله `DmsProperties` |
| `client.dms` | فراخوانی HTTP قرارداد متادیتای DMS |
| `exception` | خطاهای کاربردی که مرز وب آن‌ها را به پاسخ مناسب تبدیل می‌کند |

کنترلر به سرویس فراخوان می‌زند و سرویس با Repository یا کلاینت بیرونی کار می‌کند. مدل دامنه و سرویس به کنترلر وابسته نیستند. رکوردهای خصوصی داده آزمایشی داخل کنترلر مدیریت و projectionهای داخلی داخل Repository می‌مانند. این ساختار مسیرهای HTTP و مهاجرت‌های دیتابیس را حفظ می‌کند.
