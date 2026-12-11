# GrowPathMedia | مسیر رشد

وب‌سایت فارسی و راست‌چین مسیر رشد که از صفحات HTML اولیه به یک پروژه واقعی Spring Boot MVC با قالب‌های Mustache منتقل شده است.

## فناوری‌ها

- Java 25
- Spring Boot 4.2.0
- Maven
- Spring MVC (`spring-boot-starter-webmvc`)
- Mustache (`spring-boot-starter-mustache`)
- HTML, CSS, JavaScript، تصاویر WebP و فونت محلی Vazirmatn

## صفحات پیاده‌سازی‌شده

| صفحه | مسیر |
|---|---|
| صفحه اصلی | `/` |
| خدمات ما | `/services` |
| خبرها و مقالات | `/articles` |
| بلاگ ویدئویی | `/media` |
| تماس با ما | `/contact` |

مسیرهای قدیمی `.html` نیز برای سازگاری به همان صفحات هدایت نمی‌شوند، بلکه مستقیماً توسط Controller پاسخ داده می‌شوند.

## اجرا در محیط محلی

پیش‌نیازها:

- JDK 25
- Apache Maven 3.6.3 یا بالاتر
- در شاخه مدل داده، PostgreSQL و یک پایگاه داده اختصاصی Growth Path طبق [راهنمای اتصال](docs/testing.md#growpath-postgresql). Flyway طرح اولیه را در اولین راه‌اندازی اعمال می‌کند.

از ریشه Workspace اجرا کنید:

```bash
mvn -f GrowPathService/pom.xml spring-boot:run
```

سپس سایت را در این نشانی باز کنید:

```text
http://localhost:8080
```

برای ساخت فایل اجرایی:

```bash
mvn -f GrowPathService/pom.xml clean package
java -jar GrowPathService/target/growth-path-0.1.0-SNAPSHOT.jar
```

## ساختار پروژه

```text
GrowPathMedia/
├── Auth/                  # Independent authentication application
│   ├── pom.xml
│   └── src/               # main and test
├── DMS/                   # Independent document management application
│   ├── pom.xml
│   └── src/               # main and test
├── GrowPathService/        # Independent MVC/Mustache application
│   ├── pom.xml
│   ├── README.md
│   └── src/
│       ├── main/
│       │   ├── java/com/growthpath/
│       │   └── resources/ # templates, static assets, configuration
│       └── test/java/
├── docs/                  # Shared architecture, reports and previews
├── tests/                 # Shared offline browser and structure tests
├── .agents/skills/
├── .claude/skills/
├── AGENTS.md
├── CLAUDE.md
├── GrowPathMedia.code-workspace
└── README.md
```

هر سه POM مستقل‌اند؛ ریشه Workspace فاقد POM و کد اجرایی است. در IntelliJ هر سه POM را به‌عنوان Maven project اضافه کنید؛ در VS Code فایل `GrowPathMedia.code-workspace` را باز کنید. برای مشاهده مستندات مشترک می‌توانید پوشه ریشه Workspace را نیز مستقیم باز کنید.


## وضعیت فعلی و محدوده این Workspace

- پنج صفحه موجود با Mustache رندر می‌شوند.
- هدر و فوتر به‌صورت partial مشترک تعریف شده‌اند.
- لینک‌های داخلی به مسیرهای Spring MVC تغییر کرده‌اند.
- تصاویر پروژه داخل `GrowPathService/src/main/resources/static/images` قرار دارند.
- فونت متغیر Vazirmatn از فایل محلی `GrowPathService/src/main/resources/static/fonts/Vazirmatn-Variable.woff2` با وزن‌های ۱۰۰ تا ۹۰۰ بارگذاری می‌شود؛ برای نمایش فونت و تصاویر محلی نیازی به اینترنت نیست. مجوز SIL OFL 1.1 در همان پوشه قرار دارد.
- فهرست عمومی اخبار و مقالات فقط خبر و مقالهٔ منتشرشده را از PostgreSQL می‌خواند. کاور خبر و مقاله از منابع ثابت می‌آید.
- گالری عمومی `/media` و `/media.html` فقط ویدئوهای منتشرشده را از PostgreSQL می‌خواند. فیلتر دسته و صفحه‌بندی سمت سرور است. پخش MP4 و کاور PNG/JPEG از DMS با تنظیمات [اتصال DMS](docs/external-services.md#growthpath-dms-publication) فعال می‌شوند. در صورت نداشتن کاور معتبر، گالری تصویر پیش‌فرض را نمایش می‌دهد.
- فرم عمومی تماس پیام معتبر را در PostgreSQL با وضعیت `NEW` ذخیره می‌کند. صندوق مدیریت هنوز دادهٔ آزمایشی را نمایش می‌دهد.
- Auth Service و Document Management Service هنوز به این پروژه متصل نشده‌اند؛ سورس هر دو سرویس اکنون در Workspace است؛ قراردادهای بررسی‌شده در `docs/external-services.md` و اتصال زنده در Backlog ثبت شده‌اند.
- شاخه مدل داده شامل Entityها و Repositoryهای JPA و مهاجرت‌های Flyway است. [مهاجرت V2](GrowPathService/src/main/resources/db/migration/V2__align_data_with_ui.sql) سقف فیلدها و قیود انتشار و اعلان را با فرم‌ها هماهنگ می‌کند. گردش‌های فعلی UI همچنان با داده نمونه کار می‌کنند.
- هر هشت بخش پنل مدیریت (داشبورد، اخبار و مقالات، بلاگ چندرسانه‌ای، کتابخانه رسانه، دیدگاه‌ها، کاربران، ارتباط با مراجعین و تنظیمات سایت) برای بررسی محلی UI پیاده‌سازی شده‌اند.

## نسخه و وضعیت ساخت

Growth Path از Java 25 و Spring Boot 4.2.0 استفاده می‌کند. در صحت‌سنجی ۲۰۲۶-۱۲-۰۹، `clean verify` با JDK 25 و Maven 3.9.12 در هر سه پروژه موفق شد. جزئیات اجرای HTTP محلی، بررسی مرورگر و تست‌های پایگاه داده که اجرا نشدند در [گزارش صحت‌سنجی](docs/test-report.md#verification-2026-12-09) ثبت شده‌اند.

## Admin dashboard — UI milestone

- `/admin` redirects to `/admin/dashboard`.
- `/admin/dashboard` renders the approved RTL dashboard direction using Mustache and the existing local Vazirmatn font.
- `templates/admin/partials/` contains the shared head, icons, sidebar and topbar for future admin pages.
- `AdminDashboardController` supplies illustrative data to the template. The chart and distribution ring are illustrative UI elements, not live analytics.
- Search filters recent comments, contact messages and activities locally. Unimplemented menu actions show an explicit placeholder message rather than navigating to a missing page.
- No database, auditing, Auth Service, DMS, login, or other admin pages have been implemented in this milestone. The dashboard is unauthenticated and is for local UI review only; do not expose it publicly.
- Four metrics (content, comments, contact messages and users), a comment-status ring and a 30-day example views chart follow the approved revised dashboard. All data is fictional.

## پنل مدیریت اخبار و مقالات — طرح Hybrid

در این مرحله فقط UI و گردش کار نمونه ایجاد شده است. داشبورد و صفحات عمومی قبلی حفظ شده‌اند.

| مسیر | کاربرد |
| --- | --- |
| `/admin/articles` | جدول بدون Thumbnail، فیلتر، جست‌وجو، آمار نمونه و صفحه‌بندی |
| `/admin/articles/create` | ایجاد مقاله یا خبر در صفحه مستقل |
| `/admin/articles/{id}/edit` | ویرایش در صفحه مستقل |
| `/admin/articles/{id}/preview` | پیش‌نمایش مستقل |
| `POST /admin/articles/save` | ذخیره یا انتشار آزمایشی |
| `POST /admin/articles/{id}/action` | حذف، بایگانی یا تغییر وضعیت با Modal |
| `POST /admin/articles/categories` | ایجاد دسته‌بندی نمونه با Modal |

- داده‌های نمونه و تغییرات در HTTP session ذخیره می‌شوند؛ با پایان نشست یا راه‌اندازی مجدد ممکن است از بین بروند. جدول و آمار این صفحه از همین داده‌های نمونه محاسبه می‌شوند؛ داشبورد قبلی هنوز داده‌های نمونه مستقل دارد.
- جست‌وجو، فیلتر، صفحه‌بندی و بازگشت از ویرایشگر در مرورگر پیاده‌سازی شده‌اند. وضعیت فیلترها در sessionStorage نگهداری می‌شود؛ اگر محتوا با فیلترهای موجود سازگار نیست با پاک کردن فیلترها دیده می‌شود.
- ویرایشگر فعلاً Markdown سبک با پیش‌نمایش امن DOM است؛ WYSIWYG کامل در مرحله بعد تعیین می‌شود. فایل تصویر فقط پیش‌نمایش محلی و نام فایل دارد و آپلود واقعی انجام نمی‌شود.
- هنوز Auth Service، DMS، دیتابیس، انتشار واقعی در بخش عمومی، امنیت/CSRF و گزارش‌گیری واقعی متصل نشده‌اند. این نسخه فقط برای بررسی محلی UI است و نباید روی اینترنت یا شبکه عمومی منتشر شود.
- منوی مشترک و فونت محلی از نسخه تأییدشده داشبورد حفظ شده‌اند. از تاریخ میلادی ISO برای نمونه‌ها استفاده شده است.

گزارش آخرین بازبینی و تست‌ها در `docs/test-report.md` و روش اجرای مجدد در `docs/testing.md` آمده است.

## کنترل کیفیت و قواعد تحویل

- قواعد الزامی ادامه توسعه در `AGENTS.md` ثبت شده‌اند.
- تست‌های Java در `GrowPathService/src/test/java/` و تست‌های مرورگر آفلاین در `tests/test_ui.py` قرار دارند.
- قبل از تحویل هر تغییر، `mvn clean verify` در ماژول‌های متأثر و تست‌های رگرسیون مرتبط را اجرا کنید. نتیجه واقعی اجرا و موارد مسدودشده باید ثبت شوند.
- در این نسخه، `server.address=127.0.0.1` به‌صورت پیش‌فرض تنظیم شده تا پنل آزمایشی بدون احراز هویت تصادفاً روی شبکه عمومی در دسترس نباشد.
- صفحه‌بندی و فیلترهای مقاله هنگام بازگشت از ویرایشگر حفظ می‌شوند؛ در صورت کاهش تعداد نتایج، صفحه به محدوده معتبر محدود می‌شود.
- دکمه‌های شبکه‌های اجتماعی هنوز نشانی واقعی ندارند و به‌صورت غیرفعال مشخص شده‌اند.

## اتصال کتابخانه و مدیریت ویدئو

برای اجرای یکپارچهٔ `/admin/media` و `/admin/videos`، Auth و DMS را اجرا کنید و `GROWTHPATH_ADMIN_MEDIA_ENABLED=true`، `GROWTHPATH_AUTH_BASE_URL` و [تنظیمات DMS](docs/external-services.md#growthpath-dms-publication) را در محیط Growth Path وارد کنید. برای اجرای محلی می‌توان هر سه برنامه را روی `127.0.0.1` و پورت‌های متفاوت اجرا کرد. در مرورگر با حساب `ROLE_ADMIN` در `/login` سرویس Auth روی همان hostname وارد شوید، سپس پنل Growth Path را باز کنید.

در کتابخانه، ویدئوی MP4 و کاور PNG یا JPEG را بارگذاری کنید. در مدیریت ویدئو دسته‌ای موجود را انتخاب کنید یا دسته‌ای بسازید، فایل‌ها را از انتخابگر بردارید و ویدئو را منتشر کنید. سپس پخش را در `/media` بررسی کنید. بایگانی، ویدئو را از گالری عمومی برمی‌دارد و فایل همچنان برای مدیر در کتابخانه در دسترس است. با خاموش بودن گزینهٔ اتصال، همان گردش آزمایشی پنل اجرا می‌شود.

## پنل مدیریت ویدئو — Hybrid

- `/admin/videos` فهرست متنی، آمار وضعیت، جست‌وجو، فیلترها و صفحه‌بندی؛ بدون Thumbnail در جدول.
- `/admin/videos/create` و `/admin/videos/{id}/edit` ویرایشگر مستقل، `/admin/videos/{id}/preview` پیش‌نمایش.
- Modal برای حذف، بایگانی، تغییر وضعیت، دسته‌بندی و انتخاب رسانه.
- لینک از Sidebar و دکمه افزودن ویدئو در داشبورد برقرار است.
- در حالت آزمایشی، داده‌ها مختص HTTP Session هستند. Media Picker شامل سه تصویر و سه کلیپ کوتاه آزمایشی بدون صدا است. فایل‌های انتخابی از دستگاه فقط در مرورگر پیش‌نمایش می‌شوند؛ بایت فایل ذخیره نمی‌شود و انتشار عمومی انجام نمی‌شود.
- گزارش کنترل کیفیت `docs/test-report.md`، نقشه سرویس‌ها `docs/services.md` و وضعیت پروژه `docs/project-status.md` را ببینید.
- UI مدیریت ویدئو با ورود به مرحله طراحی کتابخانه رسانه پذیرفته شده است.

## Skillهای توسعه

23 Skill (19 عمومی و 4 تطبیق‌یافته) در `.agents/skills/` و نسخه همسان در `.claude/skills/` قرار دارند. راهنمای استفاده و منبع به ترتیب در `docs/skills.md` و `docs/skill-sources.md` ثبت شده‌اند. دستورالعمل الزامی توسعه در `AGENTS.md` تکمیل شده است. این تغییر به سورس اجرایی، وابستگی‌های Maven یا پیشرفت UI دست نمی‌زند.

## نقشه راه فاز دوم

رزرو نوبت مشاوره (Consultation Appointment Booking) پس از تکمیل و تأیید فاز اول، شامل اتصال واقعی بخش‌های داخلی، Auth Service، DMS و تست‌های یکپارچه‌سازی آغاز می‌شود. مدیریت داینامیک خدمات و درخواست‌های مشاوره نیز همراه رزرو به فاز دوم منتقل شده‌اند؛ ارسال پیام عمومی فاز اول به معنی رزرو نیست. جزئیات و Backlog پیشنهادی در بخش ۸.۱ `docs/project-status.md` ثبت شده‌اند؛ این قابلیت هنوز پیاده‌سازی نشده است.


## پنل مدیریت — کتابخانه رسانه

- مسیر `GET /admin/media` و لینک‌های Sidebar و دسترسی سریع داشبورد فعال هستند.
- نمای شبکه‌ای/فهرست، جست‌وجو، فیلتر نوع، مرتب‌سازی، صفحه‌بندی و پنل جزئیات با دانلود و پیش‌نمایش تصویر/ویدئو در دسترس است. در حالت متصل، فهرست و دانلود از DMS تأمین می‌شود.
- `DemoMediaCatalog` فهرست ثابت سه تصویر و سه کلیپ آزمایشی را با Media Picker ویرایشگر ویدئو مشترک می‌کند. اندازه‌ها مطابق بایت فایل‌های بسته هستند؛ فایل‌های ثابت حذف یا جابه‌جا نمی‌شوند.
- Modal بارگذاری، انتخاب چند فایل و Drag & Drop دارد. در حالت متصل، حداکثر ۱۰ فایل در صف قرار می‌گیرند و تک‌تک به `POST /admin/media/upload` ارسال می‌شوند. هر فایل تا ۵۰ MiB است. DMS نوع و محتوای فایل را اعتبارسنجی می‌کند.
- گروه‌بندی فقط فیلتر نوع فایل است. پوشه‌های واقعی، برچسب، سطل زباله، عملیات گروهی و حذف/ویرایش فایل روی سرور به بررسی نیاز واقعی و قرارداد DMS موکول شده‌اند. هیچ سامانه ذخیره‌سازی موازی یا وابستگی جدیدی اضافه نشده است.
- نتیجه تست‌ها و موانع فنی در `docs/test-report.md` ثبت شده‌اند.

## محدوده اصلاح‌شده فاز اول

- هشت بخش UI پنل مدیریت در مسیرهای داشبورد، اخبار و مقالات، بلاگ چندرسانه‌ای، کتابخانه رسانه، دیدگاه‌ها، کاربران، ارتباط با مراجعین و تنظیمات وب‌سایت پیاده‌سازی شده‌اند. صفحه تنظیمات چهار گروه محدود دارد و نسخه فعلی آن نمونه مرورگر است.
- خدمات فقط `ConsultationType` (Enum ثابت) است؛ کارت‌های خانه و خدمات و موضوع فرم تماس از یک فهرست استفاده می‌کنند. هیچ Entity یا جدول خدمات اضافه نشده است.
- `POST /contact` پیام را پس از اعتبارسنجی سمت سرور ثبت می‌کند. ایمیل اختیاری است و فرم سن فرزند را جمع‌آوری نمی‌کند.
- داشبورد اصلاح‌شده چهار کارت و دو نمودار نمونه، پیام‌ها و دیدگاه‌های اخیر دارد. آخرین فعالیت‌ها و دسترسی سریع قبلی حفظ شده‌اند.
- رزرو نوبت، مدیریت داینامیک خدمات و مدیریت درخواست‌های مشاوره فقط در فاز دوم بعد از تکمیل یکپارچه‌سازی توسعه داده می‌شوند.
- هر ۸ بخش پنل مدیریت و ۵ صفحه عمومی در اجرای محلی بررسی شدند. تکمیل Backend، اتصال Auth/DMS و کنترل دسترسی پنل برای استفاده واقعی باقی مانده‌اند.

## Comment moderation
`/admin/comments` — fictional tab-local moderation; no backend mutation. Shared sidebar fills the viewport and document column.

## پنل مدیریت — ارتباط با مراجعین

- `GET /admin/contacts` — فهرست پیام‌های فرضی، جست‌وجو در نام/ایمیل/موضوع/متن، فیلتر وضعیت، مرتب‌سازی و صفحه‌بندی؛ جزئیات و یادداشت داخلی در همان صفحه.
- وضعیت‌های `NEW`, `IN_PROGRESS`, `RESOLVED`؛ ذخیره/انصراف، هشدار کنارگذاشتن تغییرات هنگام تغییر پیام یا بستن جزئیات.
- Sidebar و دکمه مشاهده همه و دسترسی سریع داشبورد به مسیر جدید متصل‌اند؛ کارت و پیام‌های اخیر داشبورد با تغییرات آزمایشی همان تب هماهنگ می‌شوند.
- هیچ پیام واقعی دریافت یا ارسال نمی‌شود. فقط وضعیت و یادداشت پیام‌های نمونه در `sessionStorage` ثبت می‌شود. از ورود اطلاعات واقعی خودداری کنید؛ اتصال فرم عمومی، پایگاه داده و Auth و حفاظت CSRF در فاز Backend باقی است.
- نمایش موبایل با ردیف‌های واکنش‌گرا؛ ارتفاع کامل Sidebar مشترک حفظ شده است. بدون CRM، تیکتینگ، ارسال پاسخ، رزرو یا وابستگی جدید.
- نتیجه اجرای تست‌های این بخش در [گزارش صحت‌سنجی](docs/test-report.md#verification-2026-12-09) آمده است.

## مدیریت کاربران و Workspace سه‌پروژه‌ای
- مسیر `/admin/users`، آواتار ثابت، فیلتر و جزئیات، ایجاد آزمایشی فقط مدیر/کاربر پنل، ویرایش و تأیید تغییر وضعیت. هیچ ایجاد حساب عادی از پنل وجود ندارد. اطلاعات نمونه فقط در نشست مرورگرند؛ ورود اطلاعات واقعی ممنوع.
- دو پروژه مستقل `Auth/` و `DMS/` از سورس ارسالی وارد شده‌اند. Growth Path روی Java 25/Spring Boot 4.2.0 و Auth/DMS روی Java 25/Spring Boot 4.1.2 (نسخه اصلی) هستند. `GrowPathMedia.code-workspace` را باز کنید یا هر سه POM را جداگانه در IDE import کنید.
- اجرای Growth Path: `mvn -f GrowPathService/pom.xml spring-boot:run` در ریشه Workspace، 8080. برای Auth و DMS به README همان پوشه‌ها مراجعه کنید؛ Auth محلی روی 8082 اجرا شود تا با 8080 تداخل نکند، DMS روی 8081.
- `docs/external-services.md`: قراردادهای واقعی، محدودیت‌های DMS، فیلدهای پروفایل و موارد مورد نیاز Auth. هنوز اتصال HTTP واقعی، مدیریت حساب واقعی یا امنیت Growth Path فعال نشده است؛ برنامه فقط روی loopback.
- هر سه پروژه را جدا با JDK 25 و `mvn -f <module>/pom.xml clean verify` از ریشه Workspace بررسی کنید؛ گزارش واقعی در `docs/test-report.md`. رزرو نوبت در فاز دوم.


## هویت بصری و راهنمای فارسی
نام نمایشی فارسی **مسیر رشد** و نام نمایشی انگلیسی **Growthpath** است؛ نام Workspace اکنون GrowPathMedia است؛ artifactId، packageهای Java و آدرس‌ها بدون تغییر هستند. همه قالب‌های فعلی Growth Path از `css/tooltips.css` و `js/tooltips.js` در Head مشترک استفاده می‌کنند. در کنترل‌هایی که نام نمایشی کافی نیست، `data-tooltip="راهنمای فارسی"` تعیین می‌شود. Hover، فوکوس صفحه‌کلید و Escape پشتیبانی می‌شوند. برای صفحات مستقل Auth صرفاً راهنمای بومی `title` اضافه شده تا نیازی به بازکردن مسیرهای عمومی جدید نباشد. صفحه `/admin/settings` چهار تب اطلاعات عمومی، تماس، شبکه‌های اجتماعی و تنظیمات اختیاری ایمیل دارد. مقادیر متنی فقط در `sessionStorage` نشست مرورگر نگهداری می‌شوند و فایل‌های انتخابی فقط پیش‌نمایش محلی هستند؛ اتصال پایدار به Backend و DMS هنوز انجام نشده است.


## پنل مدیریت — تنظیمات وب‌سایت

- مسیر: `GET /admin/settings`؛ لینک Sidebar و دسترسی سریع داشبورد فعال است.
- چهار تب: اطلاعات عمومی (لوگو، فاوآیکون، تصویر اصلی صفحه نخست، رنگ‌های اصلی)، اطلاعات تماس مرکز، لینک واتساپ/تلگرام/اینستاگرام و دریافت اختیاری پیام فرم تماس از طریق ایمیل.
- حذف‌شده طبق تصمیم محصول: SEO صفحه تنظیمات، تنظیمات پیشرفته، آدرس/دامنه سایت، زبان پیش‌فرض، توضیح کوتاه، نام سایت و عنوان کوتاه. نام برند ثابت «مسیر رشد» است؛ تنظیمات SEO ویرایشگر مقاله مستقل باقی می‌ماند.
- ذخیره فعلی صرفاً نشست مرورگر است. فایل‌ها به DMS ارسال نمی‌شوند، ایمیلی فرستاده نمی‌شود و endpoint تغییرات وجود ندارد. این UI برای داده واقعی یا انتشار عمومی آماده نیست.
- پیش‌نمایش: `docs/previews/admin-settings.png`.
