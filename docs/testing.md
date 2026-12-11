# راهنمای اجرای تست‌های Growth Path

## تست Java (واحد و یکپارچه)

پیش‌نیاز: JDK 25، Maven و دسترسی به مخازن وابستگی‌ها. از ریشه پروژه:

```bash
java -version
mvn -version
mvn -f GrowPathService/pom.xml clean verify
mvn -f Auth/pom.xml clean verify
mvn -f DMS/pom.xml clean verify
```

JUnit Jupiter از وابستگی `spring-boot-starter-test` استفاده می‌کند. تست‌های Growth Path شامل ۴۲ تست واحد، ۲۲ تست HTTP و ۲۲ تست یکپارچه برای Repository، مهاجرت و اعتبارسنجی انتشار هستند.

| کلاس | نوع | تعداد متد تست | پوشش |
|---|---|---:|---|
| `MediaServiceTest` | واحد | ۲ | تنظیم صفحه خارج از محدوده، ساخت کارت و جلوگیری از تماس با DMS برای محتوای غیرعمومی |
| `PublicMediaHttpTest` | HTTP | ۳ | PostgreSQL و DMS آزمایشی روی loopback. گالری، فیلتر، صفحه‌بندی، فایل کامل و تک‌بازه، کاور، HEAD و پاسخ‌های خطا |
| `ConnectedAdminMediaHttpTest` | HTTP | ۲ | Auth و DMS آزمایشی روی loopback و PostgreSQL موقت. مجوز مدیر و CSRF، بارگذاری، انتخاب، انتشار، پخش و آرشیو |
| PageControllerTest | Unit | 4 | مسیر و SEO، منوی فعال، فهرست ثابت خدمات و مدل صفحه‌های خانه و خدمات |
| ContentServiceTest | Unit | 3 | عناوین خانه، حالت محتوای خالی و محدودسازی جست‌وجوی فهرست عمومی مقاله |
| SiteSettingsServiceTest | Unit | 3 | اطلاعات عمومی، اعتبار پیوندهای اجتماعی و حالت تنظیمات خالی |
| AdminDashboardControllerTest | Unit | 3 | Redirect، مدل چهار شاخص و جمع وضعیت‌های دیدگاه |
| AdminArticlesControllerTest | Unit | 6 | ایجاد/ویرایش/انتشار، پیش‌نمایش، اعتبارسنجی، بایگانی/حذف، شناسه نامعتبر، دسته‌بندی و جداسازی نشست |
| AdminVideosControllerTest | Unit | 7 | ایجاد/ویرایش/انتشار آزمایشی، شناسه و نوع رسانه، نام فایل، اعتبارسنجی، عملیات کوتاه و جداسازی نشست |
| AdminMediaControllerTest | Unit | 3 | مدل کتابخانه مشترک، اندازه/شناسه و انتخاب نوع‌دار |
| AdminCommentsControllerTest | Unit | 1 | View و پرچم منوی مدیریت دیدگاه‌ها |
| AdminContactsControllerTest | Unit | 1 | View صندوق پیام مراجعین بدون داده واقعی |
| AdminUsersControllerTest | Unit | 1 | View مدیریت حساب و پرچم‌های مشترک |
| AdminSettingsControllerTest | Unit | 1 | چهار گروه تنظیمات و عدم وجود مدل/ذخیره واقعی |
| ContactServiceTest | Unit | 7 | ثبت پیام، ارقام فارسی، موضوع ثابت، ایمیل اختیاری و رد ورودی نامعتبر |
| GrowthPathHttpTest | Integration | 17 | اجرای Spring Boot روی پورت تصادفی، رندر واقعی Mustache، مسیرها، فایل‌ها، درخواست‌های POST، جداسازی نشست و تنظیمات GET-only |
| ContentLikeRepositoryTest | Integration | 1 | شمارش لایک هر محتوا و بازیابی لایک بر اساس هر دو بخش کلید مرکب در PostgreSQL |
| GrowthPathDatabaseMigrationTest | Integration | 1 | ثبت نسخه‌های ۱ و ۲ در تاریخچه Flyway و وجود ۹ جدول دامنه |
| UiDataModelAlignmentTest | Integration | 11 | جست‌وجو و فیلتر، سقف فیلدهای فرم، قواعد انتشار و اعتبارسنجی گیرنده در JPA و PostgreSQL |
| ContentPublicationServiceTest | Integration | 9 | انتشار ویدئوی مجاز، حفظ تاریخ اول، رد فایل نامعتبر یا ناموجود و رد انتشار هنگام خطای DMS |

خروجی Maven/Surefire در `<module>/target/surefire-reports/` ثبت می‌شود. تست‌های یکپارچه Growth Path در شاخه مدل داده با PostgreSQL اجرا می‌شوند و Auth و DMS برای این اجرا لازم نیستند.

تست‌های اختیاری پایگاه داده Auth و DMS با `RUN_DB_INTEGRATION_TESTS=true` و پایگاه داده آزمایشی پیکربندی‌شده اجرا می‌شوند. تست‌های PostgreSQL مبتنی بر Testcontainers در DMS به Docker فعال نیاز دارند. نتیجه شاخه مدل داده در [گزارش تطبیق مدل با رابط کاربری](test-report.md#ui-data-alignment-2026-12-09) آمده است.

<a id="growpath-postgresql"></a>
### اتصال و مهاجرت پایگاه داده Growth Path

اتصال پیش‌فرض برنامه به PostgreSQL محلی در `jdbc:postgresql://127.0.0.1:5432/growthpath` با کاربر `growthpath` است. پایگاه داده را با مالکیت همان کاربر ایجاد کنید و رمز آن را با `SPRING_DATASOURCE_PASSWORD` در محیط اجرا تنظیم کنید. تنظیمات URL و نام کاربر را هم می‌توان با متغیرهای Spring تغییر داد.

برای تست‌ها یک دیتابیس اختصاصی و خالی PostgreSQL بسازید و از ریشه Workspace اجرا کنید. در نمونه زیر، نام کاربر و پایگاه داده را با مقادیر محیط آزمون جایگزین کنید.

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://127.0.0.1:5432/growpath_test'
$env:SPRING_DATASOURCE_USERNAME = 'growpath_test'
mvn -B -f GrowPathService/pom.xml clean verify
```

Flyway در راه‌اندازی روی پایگاه خالی V1 و V2 را اعمال می‌کند. Hibernate پس از مهاجرت، طرح را در حالت `validate` با نگاشت‌های JPA تطبیق می‌دهد. اجرای محلی PostgreSQL برای این تست‌ها کافی است. تست انتشار از پاسخ محلی آزمایشی مطابق قرارداد متادیتای DMS استفاده می‌کند.

اگر طرح قبلی را دستی اجرا کرده‌اید، Flyway به‌طور پیش‌فرض برای طرح بدون تاریخچه متوقف می‌شود. برای حفظ داده‌های موجود، ابتدا تطابق کامل طرح با V1 را روی نسخه پشتیبان بررسی کنید. سپس فقط برای اولین اجرا روی همان پایگاه، `SPRING_FLYWAY_BASELINE_ON_MIGRATE=true` را تنظیم کنید تا نسخه ۱ به‌عنوان مبنا ثبت شود. پس از ثبت مبنا، متغیر را از محیط اجرا بردارید. برای پایگاه خالی، راه‌اندازی معمول طرح را ایجاد می‌کند.

ارتقا از V1 به V2 سقف فیلدها را افزایش می‌دهد و ردیف‌های فعلی را بازنویسی نمی‌کند. اگر V1 دارای محتوای منتشرشده بدون تاریخ یا فایل ضروری، یا اعلان فعال بدون گیرنده معتبر باشد، ابتدا داده ناسازگار را متناسب با وضعیت واقعی اصلاح کنید و مهاجرت را دوباره اجرا کنید.

## تست مرورگر آفلاین (UI regression)

Python 3 و Chromium لازم است. در ویندوز:

```powershell
py -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r tests/requirements.txt
python -m playwright install chromium
python -X utf8 tests/test_ui.py
```

در ویندوز برای اجرای دستورهای دیگر تست مرورگر و برند نیز از `python -X utf8 ...` استفاده کنید تا فایل‌های فارسی با UTF-8 خوانده شوند.

در Linux یا macOS:

```bash
python3 -m venv .venv
source .venv/bin/activate
python -m pip install -r tests/requirements.txt
python -m playwright install chromium
python tests/test_ui.py
```

اگر Chromium محلی از قبل نصب شده است، می‌توان مسیر آن را با متغیر محیطی `CHROMIUM_PATH` مشخص کرد. نمونه Linux: `CHROMIUM_PATH=/usr/bin/chromium python tests/test_ui.py`.

این مجموعه تست‌های مرورگر از قالب‌های واقعی، JS و CSS پروژه استفاده می‌کند. رندرکننده سبک fixture فقط دستورات Mustache مورد استفاده فعلی را پشتیبانی می‌کند. برای اجرای بدون شبکه، منابع در صفحه آزمایشی درج می‌شوند، کلیک لینک داخلی ضبط و مقصد از fixture رندر می‌شود و sessionStorage آزمایشی جایگزین storage واقعی می‌شود. نتیجه این تست‌ها به معنی موفقیت رندر واقعی JMustache، درخواست HTTP، عملیات POST یا اجرای سرور نیست. آن موارد تحت پوشش تست Java یکپارچه هستند.

## بررسی Syntax جاوااسکریپت

با Node.js در ریشه پروژه:

```bash
node --check GrowPathService/src/main/resources/static/js/script.js
node --check GrowPathService/src/main/resources/static/js/admin.js
node --check GrowPathService/src/main/resources/static/js/admin-articles.js
node --check GrowPathService/src/main/resources/static/js/admin-videos.js
node --check GrowPathService/src/main/resources/static/js/admin-media.js
```

## محدوده و ملاحظات

- گزارش فعلی: `docs/test-report.md`.
- برای هر مرحله جدید، تست‌های مربوط به صفحه و رفتارهای قبلی در معرض تغییر را اضافه و اجرا کنید.
- ثبت موفقیت تست‌های اجرا نشده ممنوع است. Auth/DMS، دیتابیس، CSRF و انتشار واقعی محتوا هنوز پیاده‌سازی نشده‌اند و تست مربوط به آن‌ها پس از پیاده‌سازی الزامی است.

## تست ساختاری Skillها

`python -m unittest discover -s tests -p test_skills.py -v` نام‌ها، ساختار، همسانی دو مسیر، فایل‌های مرجع و مستندات الزامی را بررسی می‌کند. این تست قابلیت اجرایی Skillها در IDE یا اجرای اپلیکیشن را اثبات نمی‌کند.


## تست مرحله کتابخانه رسانه

`AdminMediaControllerTest` سه تست برای مدل مشترک، اندازه/شناسه فایل و lookup نوع‌دار دارد. `GrowthPathHttpTest` یک سناریوی جدید برای مسیر، فایل‌های ثابت و نبود مسیر upload اضافه می‌کند. تست مرورگر چهار سناریو برای ناوبری و همسانی Media Picker، فیلتر و مرتب‌سازی و صفحه‌بندی، صف و اعتبارسنجی فایل، و Drag & Drop/موبایل دارد. محدودیت حجمی با فایل آزمایشی دارای اندازه گزارش‌شده بزرگ تست می‌شود تا تخصیص صدها مگابایت حافظه ضروری نباشد. این تست‌ها صرفاً UX validation هستند و بررسی امضای واقعی فایل، CSRF و مجوز DMS را ثابت نمی‌کنند.

```bash
CHROMIUM_PATH=/usr/bin/chromium python -m unittest discover -s tests -p test_ui.py -v
```

برای اجرای زیرمجموعه رسانه در همین محیط: `python -m unittest discover -s tests -p test_ui.py -k library -v` و `python -m unittest discover -s tests -p test_ui.py -k upload -v` (با `CHROMIUM_PATH` در صورت نیاز). اجرای واقعی HTTP و Spring Boot با Java 25 و `mvn clean verify` الزامی باقی می‌ماند.

## اصلاح محدوده فاز اول و داشبورد

دو تست Unit برای سازگاری فهرست Enum بین صفحات و مجموع وضعیت‌های دیدگاه، یک تست Integration برای منوی هشت‌بخشی و مسیرهای خارج از محدوده و دو تست مرورگر برای منو، نمودار، پیام‌ها و سازگاری خدمات و فرم تماس در این مرحله اضافه شدند. تست فرم قبلی نیز با متن پیام الزامی و نام جدید فرم به‌روز شد.

## Comment moderation and sidebar update
New offline tests: `test_comments_moderation`, `test_sidebar_full_height`. Java tests: `AdminCommentsControllerTest`, `commentsRouteRenders`.


## Contact inbox tests
`AdminContactsControllerTest` verifies the view/flags and absence of real records. `GrowthPathHttpTest.contactInboxRouteAndNavigation` verifies links, assets and absence of real POST endpoints. The offline browser suite covers filters/pagination, dashboard synchronization, note/status changes and cancel, invalid stored data and mobile visibility.

```bash
CHROMIUM_PATH=/usr/bin/chromium python -m unittest discover -s tests -p test_ui.py -k contact_inbox -v
CHROMIUM_PATH=/usr/bin/chromium python -m unittest discover -s tests -p test_ui.py -v
mvn -f GrowPathService/pom.xml clean verify
```
The offline browser checks use template fixtures. The Java HTTP test exercises the contact inbox on a running Spring Boot server.

## Users and imported projects
Run `mvn clean verify` separately in `GrowPathService/`, `Auth/`, `DMS/` with JDK 25. Auth adds two unit tests for optional/atomic profile updates and one H2 migration persistence test. Growth Path adds one MVC unit and one real HTTP integration test for `/admin/users`. Browser: `CHROMIUM_PATH=/usr/bin/chromium python -m unittest discover -s tests -p test_ui.py -v`; focused `-k test_users`. Fixtures verify staff-only creation, forged role/duplicate email rejection, protected manager, role filtering, status confirmation and responsive layout, session persistence and dashboard sync. These are not live authorization/API tests.


## Branding and shared tooltips
Run `python -m unittest discover -s tests -p test_branding.py -v` for source-wide brand and standalone Auth hint checks. Run `CHROMIUM_PATH=/usr/bin/chromium python -m unittest discover -s tests -p test_ui.py -k tooltip -v` (set the executable path for your OS, or omit it with Playwright Chromium installed). The three focused tests cover all current view families, pointer/focus/Escape, dynamic rows, modal placement and mobile bounds. Existing Java tests assert brand metadata and asset availability; they require the real Maven/Java 25 toolchain. Offline Chromium tests are not live server tests.


## Website settings UI tests — version 2.0

- `AdminSettingsControllerTest` verifies the view name, active navigation flag and the absence of a fake settings model.
- `GrowthPathHttpTest.websiteSettingsRenderWithOnlyTheApprovedGroups` verifies the real MVC GET route, four tab identifiers, shared links/assets and absence of POST save/upload endpoints.
- Browser tests `test_settings_navigation_tabs_and_restricted_fields`, `test_settings_validation_preview_and_session_save`, and `test_settings_mobile_layout_and_keyboard_tabs` cover the approved field scope, tab switching/keyboard navigation, color and image previews, social host validation, optional email recipient validation, session-only state and mobile width.
- The settings page intentionally has no persistent backend, no DMS upload and no email delivery. Browser tests must assert that the UI does not claim those actions succeeded.

```bash
CHROMIUM_PATH=/usr/bin/chromium python -m unittest discover -s tests -p test_ui.py -k settings -v
python -m unittest discover -s tests -p test_branding.py -v
python -m unittest discover -s tests -p test_skills.py -v
node --check GrowPathService/src/main/resources/static/js/admin-settings.js
mvn -f GrowPathService/pom.xml clean verify
```

## بررسی ساختار Workspace

از ریشه `python -m unittest discover -s tests -p test_workspace_layout.py -v` را اجرا کنید. این تست‌ها وجود سه پروژه مستقل، مسیرهای IDE، استقلال وابستگی‌های Maven و مسیرهای ignore را بررسی می‌کنند. روی فایل‌سیستم ویندوز که معمولاً به بزرگی و کوچکی حروف حساس نیست، بررسی نبود `auth` ممکن است با وجود `Auth` شکست بخورد. نام ثبت‌شده پوشه‌ها را با `Get-ChildItem -Directory -Name` بررسی کنید. ساختار مصوب `Auth`، `DMS` و `GrowPathService` است.
