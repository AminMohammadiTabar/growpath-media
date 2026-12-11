# گزارش کنترل کیفیت مسیر رشد

## اتصال کتابخانه و انتشار ویدئو — ۲۰۲۶-۱۲-۱۱

`/admin/media` و `/admin/videos` در حالت متصل از نشست مدیر Auth و توکن CSRF استفاده می‌کنند. تست یکپارچهٔ HTTP درخواست بدون نشست، نقش عادی، درخواست بدون CSRF و انتشار با شناسهٔ ناشناختهٔ DMS را رد می‌کند. همین مجموعه بارگذاری، انتخاب فایل، انتشار در PostgreSQL، دسترسی از `/media` و آرشیو را پوشش می‌دهد.

| اجرا | نتیجه |
| --- | --- |
| `mvn -B -f GrowPathService/pom.xml clean verify` | ۸۶/۸۶ موفق با JDK 25 و PostgreSQL 17 موقت |
| `python -X utf8 -m unittest discover -s tests -p test_ui.py -v` | ۴۰/۴۰ موفق در Chrome |
| `node --check` برای `admin-media.js` و `admin-videos.js` | موفق |
| آزمون سرتاسری با Auth، DMS، Growth Path و Chrome | ورود مدیر در Auth، بارگذاری MP4 و PNG از کتابخانه، انتخاب هر دو در ویرایشگر، انتشار، پیش‌نمایش خصوصی، پخش عمومی، دریافت بازه با `206`، دریافت کاور و `404` پس از آرشیو موفق بود |

هر سه برنامه برای آزمون سرتاسری روی loopback و با PostgreSQL موقت و حساب آزمایشی اجرا شدند.

## گالری و پخش عمومی ویدئو — ۲۰۲۶-۱۲-۱۱

`/media` و `/media.html` فقط ویدئوهای منتشرشده را از PostgreSQL نمایش می‌دهند. تست‌ها فیلتر و صفحه‌بندی، پاسخ خالی، escape عنوان، پنهان‌ماندن پیش‌نویس و آرشیو، اعتبار مالکیت و نوع فایل، پخش کامل و جزئی، کاور، `HEAD`، بازهٔ نامعتبر و خطای DMS را پوشش می‌دهند. تست مرورگر فیلتر، تصویر جایگزین، پیام خطای پخش و بازگشت فوکوس را بررسی می‌کند.

| اجرا | نتیجه |
| --- | --- |
| `mvn -B -f GrowPathService/pom.xml clean verify` | ۸۴/۸۴ موفق با JDK 25 و PostgreSQL 17 موقت |
| `python -X utf8 -m unittest discover -s tests -p test_ui.py -v` | ۴۰/۴۰ موفق در Chrome |
| `node --check GrowPathService/src/main/resources/static/js/script.js` | موفق |
| آزمون سرتاسری با JARهای Growth Path و DMS، PostgreSQL موقت و Chrome | بارگذاری یک MP4 و یک PNG آزمایشی در DMS، دریافت فایل کامل، دریافت بایت‌های ۲۰ تا ۹۹ با `206`، دریافت کاور، پخش واقعی در مرورگر و `404` پس از آرشیو موفق بود |

آزمون سرتاسری با کلاینت DMS محدود به محدودهٔ آزمایشی و روی loopback انجام شد. راه‌اندازی در محیط استقرار به اعتبارنامه و محدودهٔ مصوب [DMS](external-services.md#growthpath-dms-publication) نیاز دارد.

## بازآرایی پکیج‌های GrowPathService — ۲۰۲۶-۱۲-۱۱

کنترلرها، DTOهای درخواست و پاسخ، پیکربندی DMS، کلاینت، Repository و خطای اعتبارسنجی تماس به پکیج مسئولیتشان منتقل شدند. مسیرهای HTTP و طرح دیتابیس در این مرحله حفظ شدند. Fixture مرورگر به مسیر جدید سورس‌ها اشاره می‌کند.

| اجرا | نتیجه |
| --- | --- |
| `mvn -B -f GrowPathService/pom.xml clean verify` | ۷۹/۷۹ موفق با JDK 25 و PostgreSQL 17 موقت |
| `python -X utf8 -m unittest discover -s tests -p test_ui.py -v` | ۴۰/۴۰ موفق در Chrome |
| تست ساختاری اسکیل‌ها و تست برند | به‌ترتیب ۶/۶ و ۲/۲ موفق |
| تطبیق پکیج Java با مسیر فایل | همه فایل‌های اصلی و تست بررسی شدند. سرویس و دامنه import از کنترلر ندارند. |


## فهرست عمومی اخبار و مقالات — ۲۰۲۶-۱۲-۱۱

`/articles` و `/articles.html` فقط خبر و مقالهٔ `PUBLISHED` را از PostgreSQL می‌خوانند. جست‌وجو روی عنوان و خلاصه انجام می‌شود. دسته‌بندی و صفحه‌بندی شش‌تایی سمت سرورند و فیلترها در لینک صفحه‌بندی حفظ می‌شوند. متن در کارت به‌صورت escapeشده نمایش داده می‌شود. متد سرویس JavaDoc و لاگ DEBUG دارد. لاگ شماره صفحه، تعداد نتیجه و فعال‌بودن فیلترها را ثبت می‌کند.

| اجرا | نتیجه |
| --- | --- |
| `mvn -B -f GrowPathService/pom.xml clean verify` | ۷۹/۷۹ با JDK 25 و PostgreSQL 17 موقت. دو تست جدید رفتار سرویس و HTTP واقعی را بررسی کردند. |
| `python -X utf8 -m unittest discover -s tests -p test_ui.py -v` | ۴۰/۴۰ موفق در Chrome، شامل کنترل‌های جست‌وجو و بازشدن متن مقاله |
| `node --check GrowPathService/src/main/resources/static/js/script.js` | موفق |

تست HTTP خواندن خبر و مقالهٔ منتشرشده، حذف محتوای پیش‌نویس و بایگانی و ویدئو از خروجی، صفحه دوم، escape متن، حالت بدون متن و حالت بدون نتیجه را با داده واقعی بررسی می‌کند. کاور DMS و مسیر مستقل جزئیات هنوز در برنامه‌اند.

## پذیرش Lombok در GrowPathService — ۲۰۲۶-۱۲-۱۱

Lombok 1.18.48 به‌عنوان پردازشگر زمان کامپایل اضافه شد. از getter و setter تولیدشده برای دسترسی ساده به Entityها، سازنده تولیدشده برای تزریق وابستگی و `@Slf4j` برای تعریف logger استفاده شد. روش‌های دارای اعتبارسنجی، کلیدهای مرکب و رفتار ثبت اطلاعات حفظ شدند.

| اجرا | نتیجه |
| --- | --- |
| `mvn -B -f GrowPathService/pom.xml clean verify` | ۷۷/۷۷ موفق با JDK 25 و PostgreSQL 17 موقت |
| `python -X utf8 -m unittest discover -s tests -p test_ui.py -v` | ۴۰/۴۰ موفق در Chrome |
| مقایسه خروجی `javap -protected` و محتویات JAR | امضای عمومی و protected هر ۱۵ کلاس تطابق داشت و JAR اجرایی فایل Lombok نداشت. |

## فرم عمومی تماس — ۲۰۲۶-۱۲-۱۱

`POST /contact` پیام معتبر را با وضعیت `NEW` ذخیره می‌کند. تأیید پس از هدایت نمایش داده می‌شود و refresh همان پیام را دوباره ثبت نمی‌کند. فرم نام، تلفن، موضوع، ایمیل اختیاری و متن پیام را اعتبارسنجی می‌کند. لاگ DEBUG فقط پذیرش یا نام فیلد نامعتبر را ثبت می‌کند.

| اجرا | نتیجه |
| --- | --- |
| `mvn -B -f GrowPathService/pom.xml clean verify` | ۷۷/۷۷ موفق با JDK 25 و PostgreSQL 17 موقت. ۷ تست واحد سرویس و ۲ سناریوی HTTP اضافه شدند. |
| `python -X utf8 -m unittest discover -s tests -p test_ui.py -v` | ۴۰/۴۰ موفق در Chrome. آزمون مرورگر، ارسال بومی فرم و حفظ موضوع انتخاب‌شده از صفحه خدمات را بررسی کرد. |
| `node --check GrowPathService/src/main/resources/static/js/script.js` | موفق |

در اجرای اولیه، تست HTTP شناسه نشست در نشانی هدایت را آشکار کرد. رهگیری نشست به کوکی محدود شد و مجموعه کامل دوباره موفق شد. اتصال صندوق مدیریت، محدودسازی نرخ ارسال و اعلان ایمیلی در مراحل بعدی باقی‌اند.

## صفحه خدمات — ۲۰۲۶-۱۲-۱۱

مسیرهای `/services` و `/services.html` از `SiteSettingsService.getPublicSettings()` با JavaDoc و لاگ DEBUG موجود استفاده می‌کنند. تست واحد اتصال مدل و تست HTTP شش کارت، لینک موضوع فرم تماس، ایمیل عمومی، پیوند مجاز و غیرفعال‌ماندن پیوند نامعتبر را بررسی کردند.

| اجرا | نتیجه |
| --- | --- |
| `mvn -B -f GrowPathService/pom.xml clean verify` | ۶۸/۶۸ موفق با JDK 25 و PostgreSQL 17 موقت |
| `python -X utf8 -m unittest discover -s tests -p test_ui.py -v` | ۴۰/۴۰ موفق در Chrome، شامل انتقال موضوع از کارت خدمات به فرم تماس |

در اجرای نخست، تست HTTP رشتهٔ escapeشدهٔ HTML را با نشانی فرم مقایسه کرد و یک assertion ناموفق شد. مقایسه پس از decode استاندارد HTML انجام شد و اجرای کامل بعدی موفق بود.

## سرویس‌های صفحه خانه — ۲۰۲۶-۱۲-۱۱

هر دو متد خواندنی خانه JavaDoc و لاگ DEBUG دارند. لاگ فقط وجود تنظیمات یا محتوا را ثبت می‌کند. برای مشاهده آن در اجرای محلی، `LOGGING_LEVEL_COM_GROWTHPATH_SERVICE=DEBUG` را تنظیم کنید.

| اجرا | نتیجه |
| --- | --- |
| `mvn -B -f GrowPathService/pom.xml clean verify` | ۶۶/۶۶ موفق با JDK 25 و PostgreSQL 17 موقت. هفت سناریوی جدید شامل نتیجه عادی، داده خالی، لینک نامعتبر، انتقال مدل و رندر دو مسیر خانه هستند. |
| `python -X utf8 -m unittest discover -s tests -p test_ui.py -v` | ۴۰/۴۰ موفق در Chrome. |

تست HTTP درج داده آزمایشی واقعی در PostgreSQL، نمایش عنوان منتشرشده، escape عنوان، پنهان‌ماندن پیش‌نویس و نمایش ایمیل عمومی را روی `/` و `/index.html` بررسی می‌کند.

<a id="ui-data-alignment-2026-12-09"></a>
## تطبیق مدل داده و رابط کاربری — ۲۰۲۶-۱۲-۰۹

V2 سقف فیلدهای SEO، تلفن و ایمیل را هماهنگ کرد و قواعد تاریخ انتشار، مرجع فایل و گیرنده اعلان را در PostgreSQL اعمال کرد. جست‌وجوی Repositoryها با فیلدهای UI آزمایش شد و بررسی انتشار ویدئو با پاسخ شبیه‌سازی‌شده HTTP طبق قرارداد متادیتای DMS انجام شد.

| فرمان یا بررسی | نتیجه |
| --- | --- |
| `mvn -B -f GrowPathService/pom.xml clean verify` | ۵۹/۵۹ موفق با JDK 25، Maven 3.9.12 و PostgreSQL 17 محلی. ۲۵ تست واحد، ۱۲ تست HTTP و ۲۲ تست Repository، مهاجرت یا انتشار |
| ارتقای پایگاه مدیریت‌شده از V1 به V2 با فایل JAR | داده معتبر موجود حفظ شد. سناریوی داده ناسازگار مهاجرت را متوقف کرد و تغییرات طرح بازگشتند. |
| `python -X utf8 -m unittest discover -s tests -p test_ui.py -v` | ۴۰/۴۰ موفق در Chrome |
| `node --check` برای فایل‌های JS | ۱۰/۱۰ موفق |

در اجرای اولیه، یک assertion تست نوع خطای ترجمه‌شده Spring را اشتباه انتظار داشت. پس از اصلاح assertion، suite کامل دوباره اجرا شد. دریافت شناسه نویسندگان بر اساس نام به قرارداد Auth و بررسی زنده DMS به تنظیم کلاینت و محدوده دسترسی واقعی وابسته است.

<a id="postgresql-flyway-2026-12-09"></a>
## راه‌اندازی PostgreSQL و مهاجرت Flyway — ۲۰۲۶-۱۲-۰۹

اتصال پیش‌فرض PostgreSQL محلی در GrowPathService تنظیم شد و طرح موجود به مهاجرت V1 منتقل شد. Flyway هنگام راه‌اندازی طرح را اعمال می‌کند و Hibernate پس از آن نگاشت‌های JPA را بررسی می‌کند.

| فرمان یا بررسی | نتیجه |
| --- | --- |
| `mvn -B -f GrowPathService/pom.xml clean verify` | موفق با JDK 25، Maven 3.9.12 و PostgreSQL 17 خالی، بدون بارگذاری دستی SQL. ۳۹/۳۹ تست موفق، شامل ۲۵ واحد، ۱۲ HTTP، ۱ Repository و ۱ مهاجرت |
| اجرای فایل JAR و بررسی `/admin` | داشبورد پس از راه‌اندازی در دسترس بود و اجرای مجدد فقط یک رکورد موفق برای مهاجرت V1 باقی گذاشت. |
| بررسی پایگاه دارای طرح قبلی | راه‌اندازی پیش‌فرض روی طرح بدون تاریخچه متوقف شد. پذیرش صریح V1 با `SPRING_FLYWAY_BASELINE_ON_MIGRATE=true` و اجرای مجدد با تنظیمات معمول، داده آزمایشی قبلی را حفظ کردند. |
| `python -X utf8 -m unittest discover -s tests -p test_ui.py -v` | ۴۰/۴۰ موفق در Chrome |
| `node --check` برای اسکریپت‌های Growth Path | ۱۰/۱۰ فایل موفق |

هر دو پایگاه بررسی موقت و روی PostgreSQL محلی بودند. برای بازتولید اجرا و نحوه پذیرش طرحی که پیش‌تر دستی ایجاد شده، [راهنمای اتصال](testing.md#growpath-postgresql) را ببینید.

<a id="content-like-repository-2026-12-09"></a>
## اصلاح Repository لایک در شاخه مدل داده — ۲۰۲۶-۱۲-۰۹

در بازبینی شاخه مدل داده، Spring Data هنگام راه‌اندازی مسیر `contentId` را روی `ContentLike` پیدا نمی‌کرد. متدهای شمارش و جست‌وجو اکنون از فیلدهای کلید مرکب `id` استفاده می‌کنند. تست یکپارچه شمارش صفر، جداسازی محتواها، یافتن جفت محتوا و کاربر و پیدا نشدن جفت ثبت‌نشده را پوشش می‌دهد.

| فرمان یا بررسی | نتیجه |
| --- | --- |
| `mvn -B -f GrowPathService/pom.xml clean verify` | موفق با JDK 25، Maven 3.9.12 و PostgreSQL 17 موقت. ۳۸/۳۸ تست شامل ۲۵ واحد، ۱۲ HTTP و ۱ تست Repository |
| `python -X utf8 -m unittest discover -s tests -p test_ui.py -v` | ۴۰/۴۰ تست مرورگر آفلاین در Chrome موفق |
| `node --check` برای اسکریپت‌های Growth Path | ۱۰/۱۰ فایل موفق |

در آن مرحله، طرح `docs/growpath/schema-v1.sql` با `psql` در PostgreSQL محلی موقت بارگذاری و نگاشت‌ها با `SPRING_JPA_HIBERNATE_DDL_AUTO=validate` بررسی شدند. از زمان افزودن Flyway، طرح روی پایگاه خالی به‌صورت خودکار اعمال می‌شود.

<a id="verification-2026-12-09"></a>
## صحت‌سنجی گزارش پروژه و سورس — ۲۰۲۶-۱۲-۰۹

هر سه پروژه روی ویندوز با Temurin JDK 25.0.4.1 و Maven 3.9.12 ساخته شدند. JDK 25 و Maven از مسیر نصب و کش محلی برای همین اجرا انتخاب شدند. نسخه‌های POM و تنظیمات سراسری سیستم در این بررسی تغییر نکردند.

| فرمان یا بررسی | نتیجه |
| --- | --- |
| `mvn -B -f GrowPathService/pom.xml clean verify` | ساخت موفق. ۲۵ تست واحد و ۱۲ تست HTTP واقعی موفق |
| `mvn -B -f Auth/pom.xml clean verify` | ساخت موفق. ۳۲ تست موفق، ۲ تست اختیاری پایگاه داده اجرا نشدند |
| `mvn -B -f DMS/pom.xml clean verify` | ساخت موفق. ۲۸ تست موفق، ۲ تست اختیاری پایگاه داده و ۷ تست PostgreSQL اجرا نشدند |
| `python -X utf8 -m unittest discover -s tests -p test_ui.py -v` | ۴۰/۴۰ موفق در ۸۷٫۵۸۲ ثانیه با Playwright 1.57.0 و `CHROMIUM_PATH` روی Chrome محلی |
| `python -X utf8 -m unittest discover -s tests -p test_branding.py -v` | ۲/۲ موفق |
| `python -m unittest discover -s tests -p test_skills.py -v` | ۶/۶ موفق |
| `python -m unittest discover -s tests -p test_workspace_layout.py -v` | ۳/۴ موفق. بررسی نبود مسیر قدیمی `auth` روی ویندوز پوشه معتبر `Auth` را پیدا کرد. نام واقعی سه پوشه با ساختار مصوب مطابقت داشت. |
| `node --check` برای فایل‌های `GrowPathService/src/main/resources/static/js/*.js` | ۱۰/۱۰ موفق |
| اجرای فایل JAR با `--server.port=0 --server.address=127.0.0.1` و بررسی HTTP | هر ۱۳ مسیر اصلی و دو صفحه ایجاد مقاله و ویدئو پاسخ ۲۰۰ دادند. هدایت `/admin` و پاسخ ۴۰۴ برای مسیرهای آتی ورود، ثبت‌نام، پروفایل و جزئیات عمومی هم تأیید شد. |
| Chrome روی همان فایل اجرایی | ۱۳ مسیر اصلی و چهار تب تنظیمات در عرض‌های ۱۴۴۰ و ۳۹۰ پیکسل بررسی شدند. خطای اجرای JavaScript یا پاسخ HTTP خطادار از سرور محلی ثبت نشد. |

گزارش‌های Maven در `target/surefire-reports/` هر ماژول ایجاد شدند. چهار تست اختیاری پایگاه داده به `RUN_DB_INTEGRATION_TESTS=true` نیاز دارند. هفت تست PostgreSQL در DMS به دلیل در دسترس نبودن Docker اجرا نشدند. اجرای اولیه تست‌های برند و مرورگر با Python 3.12 در ویندوز به خطای رمزگشایی UTF-8 برخورد کرد. اجرای مجدد با `-X utf8` موفق شد. اتصال زنده Growth Path به Auth و DMS، ذخیره پایدار و امنیت پنل همچنان در محدوده توسعه باقی مانده‌اند.

## گزارش‌های مراحل قبلی

نتایج زیر به زمان اجرای هر مرحله تعلق دارند. وضعیت فعلی Build و اجرای تست‌ها در بخش صحت‌سنجی بالای سند آمده است.

## مدیریت ویدئو (Hybrid)

### محدوده و تصمیم‌ها

مبنا `Growth-Path-workspace-quality-reviewed.zip` است. پنج صفحه عمومی، داشبورد و مدیریت اخبار و مقالات حفظ شده‌اند. صفحه مدیریت ویدئو، ویرایشگر مستقل ایجاد/ویرایش، پیش‌نمایش و Modalهای حذف، بایگانی، وضعیت، دسته‌بندی و Media Picker اضافه شده‌اند. لینک Sidebar و دکمه افزودن ویدئو داشبورد به مسیر جدید متصل شده‌اند. طراحی ویدئو محدود به ویدئو (بدون پادکست، اینفوگرافیک و Thumbnail جدول) است؛ چهار کارت آماری از داده نمونه محاسبه می‌شوند و ستون دیدگاه دارد.

## بازبینی کد

- JavaDoc و کامنت‌های هدفمند در Controller جدید، قالب‌ها، CSS، JS و تست‌ها؛ حفظ کدهای قبلی.
- اعتبارسنجی سمت سرور و مرورگر، allowlist نوع رسانه و مسیرهای ثابت، عدم استفاده از نام فایل کاربر به‌عنوان URL؛ متن پیش‌نمایش با DOM امن ساخته می‌شود.
- حفظ شمارنده‌ها و تاریخ اولین انتشار، بررسی شناسه و اکشن نامعتبر، منع انتشار آزمایشی بدون انتخاب ویدئو، جداسازی داده نشست، POST/Redirect/GET.
- فایل‌های محلی فقط برای پیش‌نمایش با Object URL استفاده می‌شوند؛ پس از خروج از ویرایشگر بایت آن‌ها در دسترس نیست. شناسه‌های کتابخانه نمونه با نوع رسانه کنترل می‌شوند. سه کلیپ ۳ ثانیه‌ای از تصاویر پروژه صرفاً برای نمایش قابلیت پخش اضافه شده‌اند؛ محتوای آموزشی واقعی نیستند.
- دو مستند `services.md` و `project-status.md` داخل docs اضافه و مطابق این مرحله اصلاح شدند.

## نتایج واقعی اجرا

| مجموعه | تعداد | نتیجه |
|---|---:|---|
| JavaScript syntax — Node.js | 4 فایل | Passed: 4 |
| Chromium offline UI regression | 20 تست | Passed: 20 (17 + 3)، بدون تست ناموفق ثبت‌شده |
| JUnit unit | 16 متد تست | Not run — blocked |
| Spring Boot HTTP integration | 6 متد تست | Not run — blocked |
| Maven build / verify | 1 تلاش | Blocked: `mvn: command not found` |

### مرورگر

دستور `CHROMIUM_PATH=/usr/bin/chromium python tests/test_ui.py` تا ۱۷ تست موفق پیش رفت، سپس در تست موبایل به محدودیت زمانی محیط برخورد کرد. سه تست آخر به‌صورت جداگانه با دستور زیر اجرا و همگی موفق شدند:

```bash
CHROMIUM_PATH=/usr/bin/chromium python tests/test_ui.py BrowserRegressionTest.test_video_mobile_picker BrowserRegressionTest.test_video_navigation_and_list BrowserRegressionTest.test_video_picker_and_cover
```

لاگ‌های واقعی: `test-logs/browser.txt` و `test-logs/browser-video-remainder.txt`. این مجموعه روی رندر fixture قالب‌های واقعی، JS و CSS، با منابع محلی inline و ناوبری/storage شبیه‌سازی‌شده اجرا شد. هیچ POST واقعی یا اجرای JMustache داخل Spring Boot تأیید نشده است. کنترل Syntax هر چهار فایل JS نیز در `test-logs/javascript-syntax.txt` ثبت شده است. ویدئوهای آزمایشی با ffprobe بررسی شدند (H.264، 640×360، ۳ ثانیه).

### Java

دستور `mvn -B clean verify` تلاش شد ولی Maven موجود نیست. `java -version` نشان داد محیط JDK 21 است، نه JDK 25. نسخه‌های توافق‌شده در pom تغییر نکردند. نتیجه در `test-logs/maven.txt` است. برای رفع مانع با JDK 25 و Maven دستور `mvn clean verify` را اجرا کنید. کامپایل و ۲۲ متد تست Java هنوز تأیید نشده‌اند.

## خارج از محدوده و گیت باز

صفحه مستقل کتابخانه رسانه هنوز پیاده‌سازی نشده است؛ Media Picker در ویرایشگر ویدئو موجود است. اتصال Auth، DMS، دیتابیس، انتشار واقعی، تعاملات واقعی و امنیت تولید هنوز انجام نشده‌اند. آمار داشبورد همچنان نمونه مستقل از داده‌های نشست است. سرور پیش‌فرض روی loopback باقی مانده است. تأیید UI توسط کاربر و گیت فنی Build/Java باز هستند. نسخه مناسب انتشار عمومی نیست.

## مرحله تکمیلی — وارد کردن Skillها (۲۰۲۶-۱۲-۰۱)

مبنا: `Growth-Path-workspace-admin-videos.zip`. این مرحله فقط راهنماهای توسعه، تنظیمات ابزارهای کدنویسی، مستندات و تست ساختاری جدید را اضافه می‌کند؛ هیچ صفحه، منطق اجرایی، Dependency یا Asset تغییر نکرده است. پیشرفت UI و وضعیت تأیید کاربر بدون تغییر است.

- از ۲۵ Skill متمایز در بسته ارسالی، ۱۹ Skill عمومی (یکی با اصلاح نام metadata) و ۴ Skill تطبیق‌یافته انتخاب شدند. نسخه‌های `.agents` و `.claude` کاملاً همسان هستند. دستورالعمل‌های اختصاصی Video KYC و معماری Microservices وارد نشده‌اند. `quality-gate-video-kyc` با `quality-gate-growth-path` جایگزین شده است.
- تست اولیه نام ناسازگار `jspecify-skill` در پوشه `jspecify` را پیدا کرد. فقط نام front matter در هر دو نسخه اصلاح و manifest به‌روزرسانی شد. لاگ اولیه برای شفافیت حفظ شده است.
- اجرای دستورات داخل Skillهای ثالث جزو این مرحله نیست. شناسایی Skillها در IDE کاربر هنوز بررسی نشده است.

| بررسی | نتیجه این مرحله | لاگ |
| --- | --- | --- |
| `python -m unittest discover -s tests -p test_skills.py -v` | ۶/۶ موفق بعد از اصلاح | `test-logs/skills-structure.txt` |
| تست ساختاری اولیه | یک failure در نام JSpecify؛ رفع شد | `test-logs/skills-structure-initial.txt` |
| مقایسه بایت‌به‌بایت با ZIP مبنا | هر ۵۱ فایل `src`، pom.xml و تست‌های مرورگر قبلی بدون تغییر؛ ۴۰ فایل عمومی Skill مطابق بسته با اصلاح نام مستند | `test-logs/skills-runtime-integrity.txt` |
| `node --check` | ۴/۴ فایل موفق | `test-logs/skills-js-syntax.txt` |
| `mvn -B clean verify` | مسدود — Maven موجود نیست و JDK 21 به جای 25 نصب است | `test-logs/skills-maven.txt` |
| UI regression | اجرای مجدد انجام نشد؛ سورس اجرایی و تست‌های قبلی بدون تغییرند. نتیجه تاریخی ۲۰/۲۰ نسخه ویدئو محفوظ است. | لاگ‌های قبلی |

گیت فنی Java/Spring Boot همچنان باز است. موفقیت تست‌های ساختاری به معنی اجرای Skillها، Build یا تست HTTP واقعی نیست.

## مرحله چهارم — کتابخانه رسانه و Modal بارگذاری (۲۰۲۶-۱۲-۰۱)

مبنا: `Growth-Path-workspace-phase2-roadmap.zip`. پس از تأیید طراحی و درخواست صریح حفظ سادگی، صفحه `GET /admin/media` و Modal صف بارگذاری به همان اپلیکیشن MVC اضافه شد. صفحات عمومی، طراحی‌های قبلی، نسخه‌های Java/Spring و وابستگی‌ها تغییر نکردند. Sidebar، دسترسی سریع داشبورد و لینک مشاهده کتابخانه در ویرایشگرها به مسیر جدید متصل هستند. فهرست نمونه یک بار در `DemoMediaCatalog` تعریف و با انتخابگر ویدئو مشترک شد. برای مقاله فقط لینک مشاهده کتابخانه اضافه شده است؛ انتخاب واقعی تصویر از DMS همچنان کار باقی‌مانده است.

### Code Review و محدودیت‌های عمدی

- قواعد `AGENTS.md`، `quality-gate-growth-path`، `clean-code`، `java-code-review`، `test-quality`، `dms-file-safety` و دستورالعمل‌های بازبینی معماری، امنیت، هم‌زمانی و قرارداد API مطالعه و در محدوده تغییر اعمال شدند.
- کاتالوگ ثابت و immutable است؛ URL از شناسه و نوع رسانه allowlisted به دست می‌آید. اندازه‌های نمونه با فایل‌های واقعی بسته تطبیق داده شده‌اند. هیچ بایت فایل جدید در سرور ذخیره نمی‌شود.
- گروه‌بندی نوع فایل به‌جای درخت پوشه واقعی، عدم ساخت سیستم برچسب، سطل زباله، مدیریت گروهی و حذف/ویرایش فایل: جلوگیری از تکرار مسئولیت DMS و خطر حذف فایل استفاده‌شده در محتوا.
- فایل جدید فقط در صف محلی مرورگر می‌ماند. کنترل اولیه نام، پسوند، MIME گزارش‌شده، صفر نبودن حجم، سقف آزمایشی ۵۰۰ MiB و ۱۰ فایل، و جلوگیری از تکرار در صف انجام می‌شود. در بازبینی، پذیرش نام بدون پسوند اصلاح شد و تست رگرسیون به آن اضافه شد. متن نام فایل از `textContent` درج می‌شود. هیچ درصد پیشرفت یا موفقیت انتقال ساختگی نمایش داده نمی‌شود.
- مدل سمت مرورگر صرفاً کنترل تجربه کاربری است؛ بررسی امضا، مجوز، سقف واقعی DMS، Streaming، مدیریت خطای ارتباط و حفاظت CSRF قبل از فعال‌سازی ارسال واقعی الزامی است. مسیر POST بارگذاری عمداً ایجاد نشده است.
- تغییرات دارای JavaDoc و کامنت‌های هدفمند در Java، Mustache، CSS، JS و تست‌ها هستند. ساختار Monolith و اجرای پیش‌فرض loopback حفظ شده‌اند. هیچ Entity یا Dependency جدیدی افزوده نشده است.

### نتایج واقعی

| بررسی | نتیجه | لاگ |
|---|---|---|
| `CHROMIUM_PATH=/usr/bin/chromium python -m unittest discover -s tests -p test_ui.py -v` | اجرای اول ۲۴/۲۴؛ اجرای نهایی پس از اصلاح نام بدون پسوند و چیدمان ۲۴/۲۴ موفق | `test-logs/media-full-ui.txt` و `test-logs/media-full-ui-final.txt` |
| تست‌های متمرکز کتابخانه و آپلود | ۲ + ۲ موفق؛ تست‌های آپلود پس از اصلاح مجدداً ۲/۲ | `test-logs/media-library-ui.txt` و `test-logs/media-upload-ui.txt` |
| `node --check` برای تمام فایل‌های JavaScript | ۵/۵ موفق | `test-logs/media-js-syntax.txt` |
| `python -m unittest discover -s tests -p test_skills.py -v` | ۶/۶ موفق | `test-logs/media-skills.txt` |
| کامپایل مستقل `DemoMediaCatalog.java` | موفق با JDK 21 موجود؛ نه Build پروژه | `test-logs/media-catalog-check.txt` |
| JUnit unit | ۱۹ تست نوشته شده (۳ جدید)، اجرا نشده | مانع Maven |
| Spring Boot integration | ۷ تست نوشته شده (۱ جدید)، اجرا نشده | مانع Maven |
| `mvn clean verify` | مسدود: Maven موجود نیست و JDK 25 نیز نصب نیست | `test-logs/media-maven.txt` |

تست Chromium روی Fixture قالب‌های واقعی، JS/CSS و منابع محلی، با رندر Mustache آفلاین و شبیه‌سازی ناوبری انجام شد. تست‌ها اجرای واقعی سرور، JMustache داخل Spring، درخواست HTTP و امنیت واقعی DMS را ثابت نمی‌کنند. برنامه رزرو نوبت مشاوره در فاز دوم محفوظ است. تأیید UI کتابخانه توسط کاربر و گیت فنی Java، Auth و DMS همچنان باز هستند.


# اصلاح محدوده فاز اول و داشبورد — ۲۰۲۶-۱۲-۰۱

## محدوده و Code Review

مبنا `Growth-Path-workspace-admin-media.zip` و طرح داشبورد اصلاح‌شده تأییدشده است. Skillهای `quality-gate-growth-path`، `clean-code`، `java-code-review`، `test-quality` و `architecture-review` برای قواعد بازبینی بررسی شدند. چهار کارت نمونه، نمودار وضعیت دیدگاه‌ها، نمودار ستونی ۳۰ روز، پیام‌ها و دیدگاه‌های اخیر، منوی مشترک هشت‌بخشی و فرم عمومی پیام به‌روز شدند. آخرین فعالیت‌ها و لینک‌های کاربردی موجود عمداً حفظ شدند. آیتم‌های هنوز طراحی‌نشده فقط پیام راهنما نشان می‌دهند و مسیر ساختگی ندارند.

- خدمات از یک Enum ثابت خوانده می‌شوند؛ کارت‌های خانه و خدمات و موضوع فرم تماس هماهنگ شده‌اند. دو لینک نادرست کارت‌های خانه (آموزشی و مهارت‌های والدگری) به شناسه صحیح اصلاح شدند.
- لینک‌های رزرو قبلی به ارتباط با ما تغییر کردند؛ فرم سن فرزند ندارد و پیام و راه تماس لازم دارد. ارسال واقعی هنوز پیاده‌سازی نشده است.
- داده‌های داشبورد فرضی و مستقل از نشست‌های آزمایشی سایر صفحات‌اند. مجموع وضعیت‌های دیدگاه ۱۰۲+۲۸+۶=۱۳۶ است؛ نمودار و کارت سازگارند.
- منوی مشترک بدون لینک مرده و با پیام صریح برای صفحات برنامه‌ریزی‌شده؛ حالت موبایل، جست‌وجو، لینک‌های قبلی، انتخاب فایل و نمایش مقاله/ویدئو در رگرسیون بررسی شدند.
- هیچ وابستگی Maven، دیتابیس، سرویس بیرونی یا فایل اجرایی رزرو اضافه نشده است. Auth/DMS، ثبت پایدار پیام، کنترل دسترسی و CSRF همچنان گیت باز و پیش‌نیاز انتشار هستند.

## نتایج واقعی اجرا

| مجموعه | نتیجه | فرمان / لاگ |
|---|---|---|
| UI regression (آفلاین) | ۲۶/۲۶ موفق، ۷۳٫۲۰۰ ثانیه | `CHROMIUM_PATH=/usr/bin/chromium python -m unittest discover -s tests -p test_ui.py -v` / `test-logs/ui-scope-revision.txt` |
| JavaScript syntax | ۵/۵ موفق | `node --check` برای هر فایل JS / `test-logs/js-scope-revision.txt` |
| Skills structure | ۶/۶ موفق | `python -m unittest discover -s tests -p test_skills.py -v` / `test-logs/skills-scope-revision.txt` |
| کامپایل مستقل Enum | موفق با JDK 21؛ نه Build پروژه | `javac -encoding UTF-8 -d /tmp/gpfix-enum src/main/java/com/growthpath/web/ConsultationType.java` |
| Unit Java | ۲۱ تست نوشته‌شده؛ اجرا نشده | Maven و JDK 25 موجود نیستند |
| Integration Java | ۸ تست نوشته‌شده؛ اجرا نشده | همان مانع |
| Maven | مسدود | `mvn clean verify` / `test-logs/maven-scope-revision.txt` |

مرورگر از رندر fixture قالب‌های واقعی و همان CSS و JS استفاده کرد؛ نتیجه معادل HTTP واقعی Spring Boot نیست. پیش‌نمایش PNG از همین رندر تهیه شده است. گیت فنی تا اجرای کامل Java 25 و Maven باز است. پس از تأیید این اصلاحات، صفحه مدیریت دیدگاه‌ها طراحی می‌شود.

## Comment moderation and sidebar update
28 distinct offline browser tests passed across multiple runs (two full batches interrupted by timeout; remaining tests rerun separately). Six skill checks passed. Maven unavailable; JDK 21 only. Java tests not executed. See comments-*.txt logs.


# مدیریت ارتباط با مراجعین — ۲۰۲۶-۱۲-۰۲

مبنا `Growth-Path-workspace-admin-comments.zip`. کاربر طراحی و پیاده‌سازی هم‌زمان خواست؛ پذیرش نهایی هنوز ثبت نشده است. Skillهای `clean-code`, `java-code-review`, `test-quality`, `security-audit`, `quality-gate-growth-path` و قواعد AGENTS بررسی شدند.

## Code Review / Security
- استفاده مجدد از shell و کنترل‌های موجود؛ هیچ وابستگی، Entity، API واقعی، CRM، رزرو یا ذخیره‌سازی سرور افزوده نشد.
- وضعیت و یادداشت فقط برای پیام‌های فرضی در نشست مرورگر ثبت می‌شوند؛ شناسه و اطلاعات ثابت نمونه از storage جایگزین نمی‌شوند. وضعیت allowlist، سقف یادداشت، خطای storage و داده خراب کنترل می‌شوند. متن به وسیله `textContent`/`value` درج می‌شود. ایمیل نمونه از دامنه `example.invalid` استفاده می‌کند.
- تغییر وضعیت و شمارنده‌های inbox و dashboard هماهنگ هستند؛ لینک‌های Sidebar و dashboard واقعی‌اند. فیلترها بدون حذف پیش‌نویس باز عمل می‌کنند و تغییر پیام/بستن پنل در صورت تغییرات ذخیره نشده تأیید می‌خواهد.
- در بازبینی، پرچم Mustache کارت پیام از رشته به Boolean تغییر کرد؛ رندر آفلاین مدل نیز متناسب شد. نمایش جزئیات سمت راست دسکتاپ و دسترسی بدون اسکرول افقی به عملیات در موبایل در بازبینی CSS اصلاح شدند.
- فرم عمومی عمداً به پیام‌های واقعی متصل نشده است. اطلاعات واقعی در نمونه وارد نشود؛ Auth، کنترل دسترسی سمت سرور، CSRF، اعتبارسنجی و ذخیره پایدار پیش از انتشار لازم‌اند.

## نتیجه واقعی تست‌ها

| بررسی | نتیجه | لاگ |
|---|---|---|
| Chromium offline full UI regression | 31/31 pass; 108.925 s | `test-logs/contacts-ui-full.txt` |
| Chromium focused UI (after final layout changes) | 3/3 pass; 4.664 s | `test-logs/contacts-ui-final-focused.txt` |
| JS syntax (all files) | 7/7 pass | `test-logs/contacts-js-syntax.txt` |
| Skills structure | 6/6 pass | `test-logs/contacts-skills.txt` |
| Java unit | 23 written, not executed | Maven/JDK blocker |
| Java HTTP integration | 10 written, not executed | Maven/JDK blocker |
| `mvn clean verify` | blocked: Maven absent; JDK 21 installed | `test-logs/contacts-maven.txt` |

تست‌های Chromium با رندر آفلاین قالب‌های واقعی، JS/CSS و منابع محلی اجرا شدند، نه HTTP واقعی Spring Boot. گیت کامپایل و ۳۳ تست Java باز است. هیچ نسخه‌ای برای عبور از تست تغییر نکرده است.

# مدیریت کاربران و ورود Auth/DMS — ۲۰۲۶-۱۲-۰۲

مبنا: `Growth-Path-workspace-admin-contacts.zip` و سورس `video-identity-verification-main.zip`. کاربر ایجاد حساب عادی از پنل را حذف و فقط ایجاد مدیر یا کاربر پنل را مجاز دانست. بررسی Skillهای `clean-code`, `java-code-review`, `test-quality`, `auth-security-mvc`, `dms-file-safety` و `quality-gate-growth-path` و قواعد AGENTS انجام شد.

## Code Review / Security
- سه پروژه مستقل، بدون افزودن وابستگی متقابل، Workflow یا پایگاه داده مشترک. Auth/DMS در نسخه اصلی 4.1.2 و Growth Path در 4.2.0؛ همه Java 25. اجرای محلی Auth با پورت 8082 از تداخل جلوگیری می‌کند.
- جدول و فرم فقط نمونه‌اند؛ DOM با `textContent` و `value` ساخته می‌شود. نقش USER در فرم ایجاد ارائه نمی‌شود و تلاش برای تزریق نقش نامجاز و ایمیل تکراری رد می‌شود. حساب مدیر جاری در UI نمونه محافظت شده است. این کنترل‌ها جایگزین authorization سمت سرور نیستند. هیچ حساب واقعی ایجاد نمی‌شود، password/credentials در UI ذخیره نمی‌شوند.
- در بازبینی تصویری، حساب مدیر جاری در صفحه اول قابل مشاهده شد. تست‌های متمرکز پس از اصلاح مرتب‌سازی دوباره اجرا شدند. پیش‌نمایش‌های واقعی آفلاین در `docs/previews/` قرار دارند.
- Auth: سه فیلد nullable، اعتبارسنجی پیش از تغییر وضعیت و دو migration V7 معادل؛ سازگار با حساب‌های قدیمی. API ثبت‌نام، KYC و نقش‌ها تغییر نکردند. دو Unit و یک H2 Integration اضافه شد. نقش PANEL_USER فقط مفهوم نمایشی است؛ قرارداد ایجاد حساب پنل و مجوزهای واقعی، تغییر API و امنیت/CSRF باز هستند. DMS بدون تغییر سورس اجرایی وارد شد. محدودیت واقعی DMS با UI قبلی متفاوت است؛ تطبیق در مرحله اتصال ضروری است.
- مقایسه SHA-256 فایل‌های واردشده: Auth ۹۶ فایل اصلی، ۳ فایل تغییر یافته و ۳ فایل اضافه‌شده؛ DMS ۷۴ فایل اصلی، بدون تغییر محتوا و یک README اضافه. هیچ فایل اصلی حذف نشده؛ `workflow/` وارد نشده است. هر سه POM از نظر XML معتبر هستند.

## نتایج واقعی

| بررسی | نتیجه | لاگ |
|---|---|---|
| Chromium offline full UI regression | 34/34 pass; 82.291 s | `test-logs/users-ui-full.txt` |
| Chromium focused after final sort | 3/3 pass; 6.043 s | `test-logs/users-ui-final-focused.txt` |
| Expanded sidebar and link coverage | 2/2 pass, separate runs | `test-logs/users-sidebar-final.txt`, `test-logs/users-links-final.txt` |
| Growth Path JavaScript syntax | 8/8 pass; new script rechecked after sort | `test-logs/users-js-syntax.txt` |
| Skills structure | 6/6 pass | `test-logs/users-skills.txt` |
| Source import / XML | pass | `test-logs/users-import-integrity.txt` |
| Growth Path Unit / HTTP | 24 + 11 written; not executed | `test-logs/users-maven-growth-path.txt` |
| Auth tests | existing + 3 new written; not executed | `test-logs/users-maven-auth.txt` |
| DMS tests | existing preserved; not executed | `test-logs/users-maven-dms.txt` |

`mvn clean verify` در ریشه اجرا نشد (Maven نصب نیست)، wrapper هر دو سرویس به دلیل DNS مخزن Maven Central شکست خورد؛ JDK 21 نصب است. هیچ Build یا تست Java و هیچ اتصال واقعی Auth/DMS تأیید نشده است. UI fixtureها از قالب‌های واقعی، JS/CSS و Assetها استفاده می‌کنند اما رندر HTTP واقعی Spring Boot نیستند. انتشار عمومی ممنوع تا تکمیل گیت امنیت و یکپارچه‌سازی.

# اصلاح برند و Tooltip فارسی — ۲۰۲۶-۱۲-۰۲

مبنا: `Growth-Path-workspace-users-auth-dms.zip`. هویت نمایشی به مسیر رشد / Growthpath اصلاح شد. از Skillهای `clean-code`, `java-code-review`, `test-quality` و `quality-gate-growth-path` و قواعد AGENTS استفاده شد. کنترل‌های معمول، پویا و dialogها از CSS/JS مشترک با textContent (بدون HTML تزریقی) استفاده می‌کنند. مقادیر فرم یا رمز عبور خوانده نمی‌شوند. Tooltip از جریان چیدمان خارج است و پس از بسته‌شدن `title` و `aria-describedby` اصلی بازگردانده می‌شوند. Auth فقط title فارسی در پنج قالب مستقل دارد و مجوزها و منطق KYC تغییر نکردند. DMS دست‌نخورده است. هیچ وابستگی، Entity یا endpoint جدید ایجاد نشده است.

| بررسی | نتیجه | لاگ |
|---|---|---|
| Chromium offline full UI regression | 37/37 pass; 77.694 s | `test-logs/branding-ui-full.txt` |
| Focused brand/tooltip after final display spelling | 3/3 pass | `test-logs/branding-tooltip-final.txt` |
| Source branding and Auth native hint tests | 2/2 pass | `test-logs/branding-static.txt` |
| JS syntax (Growth Path) | 9/9 pass | `test-logs/branding-js.txt` |
| Skills structure | 6/6 pass | `test-logs/branding-skills.txt` |
| Maven root / Auth / DMS | blocked; `mvn` absent, JDK 21 | `test-logs/branding-maven-root.txt`, `branding-maven-auth.txt`, `branding-maven-dms.txt` |

دو اجرای اولیه تست متمرکز به دلیل استفاده مجدد از locator صفحه بسته‌شده و اسکرول ضمن hover ناموفق بودند؛ fixture اصلاح شد و هر سه آزمون موفق شدند (لاگ‌های `branding-tooltip-initial.txt` و `branding-tooltip-second.txt` حفظ شده‌اند). Java unit و HTTP testهای موجود برای نام و asset مشترک به‌روزرسانی شدند؛ اجرا نشده‌اند. رگرسیون کامل روی fixtureهای آفلاین انجام شده و پس از تغییر نهایی نام انگلیسی تست‌های متمرکز دوباره اجرا شدند. پیش‌نمایش‌های UI موجود در docs/previews به‌روزرسانی شدند. در زمان گزارش نسخه ۱.۹، تنظیمات سایت هنوز طرح ساده‌شده بود و صفحه جدیدی پیاده نشده بود؛ این وضعیت در گزارش مرحله بعد (نسخه ۲.۰) تکمیل شده است.


# Website settings UI — ۲۰۲۶-۱۲-۰۲

مبنای تغییر `Growth-Path-workspace-persian-tooltips.zip` بود. صفحه `/admin/settings` با چهار تب اطلاعات عمومی، اطلاعات تماس، شبکه‌های اجتماعی و تنظیمات ایمیل اضافه شد. فیلدهای SEO، تنظیمات پیشرفته، آدرس سایت/دامنه، زبان پیش‌فرض، توضیح کوتاه، نام سایت و عنوان کوتاه در صفحه وجود ندارند. نام برند «مسیر رشد» ثابت باقی می‌ماند.

## Code Review / Scope
- `AdminSettingsController` فقط GET و مدل layout را فراهم می‌کند؛ هیچ POST یا persistence سمت سرور وجود ندارد.
- مقادیر متنی فقط در `sessionStorage` مرورگر ذخیره می‌شوند؛ فایل‌های لوگو/فاوآیکون/بنر با نوع و حجم محدود فقط پیش‌نمایش local دارند و به DMS ارسال نمی‌شوند.
- نشانی‌های شبکه اجتماعی فقط HTTPS و hostnameهای مورد انتظار را می‌پذیرند. فعال‌سازی ایمیل نیازمند گیرنده معتبر است؛ SMTP/secret در UI وجود ندارد و ایمیل واقعی ارسال نمی‌شود.
- Sidebar و دسترسی سریع داشبورد به صفحه متصل شدند. Tooltip فارسی از Head مشترک به تمام کنترل‌ها می‌رسد.
- هیچ Entity، جدول، Service، Dependency، migration یا API جدید اضافه نشد.

## نتایج اجراشده
| بررسی | نتیجه | توضیح |
|---|---|---|
| Chromium offline UI regression | ۴۰/۴۰ موفق در ۴ گروه (۱۶ + ۱ + ۱۶ + ۷) | لاگ‌ها: `settings-ui-browser-batch-01.txt`, `settings-ui-browser-mobile.txt`, `settings-ui-browser-batch-02.txt`, `settings-ui-browser-video.txt` |
| Settings browser tests | ۳/۳ موفق (focused) | ناوبری/محدوده، اعتبارسنجی/پیش‌نمایش/نشست، موبایل/صفحه‌کلید؛ `settings-ui-focused.txt` |
| Branding static tests | ۲/۲ موفق | نام برند و Tooltipهای Auth |
| Skills structure tests | ۶/۶ موفق | دو مسیر Skill همسان |
| JavaScript syntax | ۱۰/۱۰ موفق | همه فایل‌های `src/main/resources/static/js/*.js` |
| Root Java Unit | ۲۵ تست نوشته‌شده؛ اجرا نشده | JDK 25 و Maven در محیط موجود نیستند |
| Root HTTP Integration | ۱۲ تست نوشته‌شده؛ اجرا نشده | همان مانع |
| Maven build | مسدود | `java -version`: OpenJDK 21.0.12.1؛ `mvn`: command not found؛ ریشه Wrapper ندارد |

۴۰ تست UI در چهار batch مستقل اجرا و همگی موفق شدند؛ یک اجرای یکپارچه قبلی به محدودیت زمانی ابزار برخورد کرد، بنابراین batchها جداگانه تکمیل شدند. تست مرورگر از fixture آفلاین Mustache و منابع واقعی CSS/JS استفاده می‌کند؛ اجرای واقعی Spring Boot/JMustache یا POST را اثبات نمی‌کند. تست‌های Java جدید نوشته شده‌اند اما اجرا نشده‌اند. Build و گیت فنی همچنان باز است.

## Workspace restructuring — GrowPathMedia (2026-12-02)

The approved change is layout-only: `Auth`, `DMS`, `GrowPathService` are independent sibling Maven projects. The root is no longer a Maven application. Updated the IDE workspace, root and module READMEs, shared documentation, ignore paths and browser/branding fixture paths. Added documented structural regression tests. No runtime source, POM, Java namespace, assets or HTTP contract changed.

| Verification | Actual result | Log |
|---|---|---|
| `python -m unittest discover -s tests -p test_workspace_layout.py -v` | 4/4 passed | `test-logs/workspace-layout.txt` |
| `python -m unittest discover -s tests -p test_skills.py -v` | 6/6 passed | `test-logs/workspace-skills.txt` |
| `python -m unittest discover -s tests -p test_branding.py -v` | 2/2 passed | `test-logs/workspace-branding.txt` |
| `CHROMIUM_PATH=/usr/bin/chromium python -m unittest discover -s tests -p test_ui.py -v` | 40/40 passed (87.443s) | `test-logs/workspace-ui.txt` |
| `node --check` for each `GrowPathService/src/main/resources/static/js/*.js` | 10/10 passed | `test-logs/workspace-js.txt` |
| Byte comparison with prior ZIP | 255/255 original module files identical (99 Auth, 75 DMS, 81 web) | `test-logs/workspace-source-integrity.txt` |
| `mvn -B clean verify` from each module | 3 attempts blocked: Maven absent, JDK 21 instead of 25; no Java tests executed | `test-logs/workspace-maven-Auth.txt`, `workspace-maven-DMS.txt`, `workspace-maven-GrowPathService.txt` |

Browser checks use offline Mustache fixtures, not a live Spring server. IDE import, actual Maven compilation, security and live API integration remain unverified. No new behavior or dependencies were introduced. The earlier test reports retain their original historical paths.
