# مدل داده پیشنهادی و ERD مسیر رشد

**وضعیت:** پیش‌نویس گام `BE-01` برای بررسی. PostgreSQL مبنای انواع پیشنهادی این سند است و انتخاب نهایی پایگاه داده هنوز باز است.

مدل بر اساس فرم‌ها و گردش کار پنج صفحه عمومی و هشت بخش پنل مدیریت تهیه شده است. شش جدول برای بک‌اند اصلی پیشنهاد می‌شود. جدول هفتم، `site_settings`، هنگام پیاده‌سازی ذخیره دائمی تنظیمات اضافه می‌شود. صفحه فعلی تنظیمات نمونه مرورگری است.

## ERD

```mermaid
erDiagram
    categories ||..o{ contents : categorizes
    contents ||..o{ comments : receives
    contents ||--o{ content_likes : receives
    contents ||--o{ content_daily_views : tracks
    contents ||..o{ content_tags : tagged_with
    tags ||..o{ content_tags : classifies

    categories {
        bigint id PK
        varchar name UK
        timestamptz created_at
    }
    contents {
        bigint id PK
        bigint category_id FK
        varchar content_type
        varchar status
        varchar title
        varchar slug UK
        varchar summary
        text body
        varchar seo_title
        varchar seo_description
        uuid cover_document_id
        uuid video_document_id
        integer duration_seconds
        timestamptz published_at
        timestamptz created_at
        timestamptz updated_at
        uuid created_by
        uuid updated_by
    }
    comments {
        bigint id PK
        bigint content_id FK
        uuid author_user_id
        text body
        varchar status
        timestamptz created_at
        timestamptz moderated_at
        uuid moderated_by
    }
    content_likes {
        bigint content_id PK, FK
        uuid user_id PK
        timestamptz created_at
    }
    content_daily_views {
        bigint content_id PK, FK
        date view_date PK
        bigint view_count
    }
    tags {
        bigint id PK
        varchar name UK
        timestamptz created_at
    }
    content_tags {
        bigint content_id PK, FK
        bigint tag_id PK, FK
    }
    contact_messages {
        bigint id PK
        varchar full_name
        varchar phone_number
        varchar email
        varchar subject_code
        text body
        varchar status
        varchar admin_note
        timestamptz created_at
        timestamptz updated_at
        uuid updated_by
    }
    site_settings {
        smallint id PK
        uuid logo_document_id
        uuid favicon_document_id
        uuid banner_document_id
        varchar primary_color
        varchar secondary_color
        varchar accent_color
        varchar contact_phone
        varchar contact_email
        varchar contact_address
        text whatsapp_url
        text telegram_url
        text instagram_url
        boolean contact_email_enabled
        varchar contact_recipient_email
        timestamptz updated_at
        uuid updated_by
    }
```

نمودار روابط داخل پایگاه داده Growth Path را نشان می‌دهد. هر محتوا دقیقاً یک دسته دارد و می‌تواند چند دیدگاه، لایک و ردیف بازدید روزانه داشته باشد. پیام تماس و تنظیمات مستقل‌اند. ستون‌های شناسه کاربر و فایل به ترتیب مرجع بیرونی Auth و DMS هستند و از طریق API بررسی می‌شوند.

## جدول‌ها و قواعد داده

| جدول | کاربرد در UI | قواعد پیشنهادی |
| --- | --- | --- |
| `categories` | دسته‌بندی در فرم و فیلتر مقاله، خبر و ویدئو | نام، پس از پاک‌سازی فاصله‌های ابتدا و انتها، الزامی و یکتا است. حذف دسته‌ای که محتوای وابسته دارد رد می‌شود (`RESTRICT`). |
| `contents` | فهرست، ویرایش، پیش‌نمایش، انتشار و بایگانی محتوا | `content_type` یکی از `ARTICLE`، `NEWS` و `VIDEO` است. `status` یکی از `DRAFT`، `PUBLISHED` و `ARCHIVED` است. عنوان، دسته و `slug` الزامی‌اند. قید یکتا بر `slug` در کل سیستم اعمال می‌شود و خلاصه اختیاری است. صفحه عمومی فقط وضعیت `PUBLISHED` را می‌خواند. زمان اولین انتشار در `published_at` ثبت می‌شود و برای محتوایی که هنوز منتشر نشده، خالی است. حذف محتوا به‌صورت سلسله‌مراتبی دیدگاه‌ها، لایک‌ها، بازدیدها و برچسب‌های وابسته را حذف می‌کند (`CASCADE`). |
| `comments` | ثبت دیدگاه و بررسی آن در پنل | محتوا، نویسنده، متن و زمان ثبت الزامی‌اند. مقدار اولیه `PENDING` است، مدیر مجاز آن را به `APPROVED` یا `REJECTED` تغییر می‌دهد و فقط دیدگاه تأییدشده روی محتوای منتشرشده نمایش داده می‌شود. شناسه و زمان بررسی تا پیش از بررسی خالی‌اند. حذف به‌صورت `CASCADE` با حذف محتوا. |
| `content_likes` | لایک و لغو لایک | کلید اصلی مرکب `(content_id, user_id)` حداکثر یک لایک فعال برای هر کاربر و محتوا را تضمین می‌کند. لغو لایک همان ردیف را حذف می‌کند. حذف به‌صورت `CASCADE` با حذف محتوا. |
| `content_daily_views` | شمارنده بازدید محتوا و نمودار ۳۰ روزه داشبورد | کلید اصلی مرکب `(content_id, view_date)` یک ردیف برای هر محتوا در هر روز می‌سازد. شمارنده نامنفی است و افزایش آن باید اتمی باشد. نمودار با جمع شمارنده‌ها برای هر روز ساخته می‌شود. حذف به‌صورت `CASCADE` با حذف محتوا. |
| `tags` | برچسب‌گذاری مقالات و محتوا | نام برچسب، پس از پاک‌سازی فاصله، الزامی و یکتا است. حذف برچسبی که محتوای وابسته دارد رد می‌شود (`RESTRICT`). |
| `content_tags` | رابطه many-to-many محتوا و برچسب | کلید اصلی مرکب `(content_id, tag_id)`. هر محتوا می‌تواند چند برچسب داشته باشد و هر برچسب به چند محتوا مرتبط باشد. حذف به‌صورت `CASCADE` با حذف محتوا و `RESTRICT` با حذف برچسب. |
| `contact_messages` | فرم عمومی تماس و صندوق پیام پنل | نام، تلفن، موضوع و متن الزامی‌اند. ایمیل و یادداشت داخلی اختیاری‌اند. موضوع با کد ثابت `ConsultationType` یا `OTHER` ذخیره می‌شود. وضعیت اولیه `NEW` است و می‌تواند به `IN_PROGRESS` و `RESOLVED` تغییر کند. سقف یادداشت داخلی مطابق UI فعلی ۱۰۰۰ نویسه است. |
| `site_settings` | ذخیره دائمی چهار تب تنظیمات در مرحله بعدی | یک ردیف برای کل سایت با کلید ثابت `id = 1`. فایل‌ها با UUID، رنگ‌ها با قالب `#RRGGBB` و لینک‌ها با HTTPS و میزبان مجاز همان شبکه ذخیره می‌شوند. گیرنده اعلان فقط هنگام فعال بودن اعلان ایمیلی الزامی است. |

### محتوای مشترک و انتشار

- خبر و مقاله متن الزامی و فیلدهای اختیاری عنوان و توضیحات SEO دارند. توضیحات ویدئو، کاور و مدت ویدئو اختیاری‌اند. مدت به ثانیه و در صورت مشخص بودن از متادیتای معتبر ثبت می‌شود. پیش‌نویس ویدئو می‌تواند بدون فایل ذخیره شود و انتشار آن به فایل معتبر در DMS نیاز دارد.
- جدول مشترک `contents` برای هر سه نوع محتوا شناسه واحد فراهم می‌کند. دیدگاه، لایک، بازدید و برچسب‌ها به همان شناسه کلید خارجی دارند. مسیرهای جداگانه مدیریت اخبار و مقالات و مدیریت ویدئو بر اساس نوع محتوا فیلتر می‌شوند. مسیر عمومی جزئیات باید هم نوع و هم وضعیت انتشار را بررسی کند.
- برچسب‌ها (Tags) برای دسته‌بندی دقیق‌تر و فیلتر مقالات استفاده می‌شوند. یک محتوا می‌تواند چند برچسب داشته باشد و UI فرم ویرایش و فیلترها باید این قابلیت را پشتیبانی کنند.
- زمان‌های ایجاد و تغییر برای استخراج فعالیت‌های اخیر استفاده می‌شوند. شناسه‌های `created_by` و `updated_by` از حساب Auth گرفته می‌شوند و برای عملیات سیستمی مجاز می‌توانند خالی باشند. تاریخچه کامل تغییرات در صورت نیاز جداگانه ارزیابی می‌شود.
- ایندکس‌های پیشنهادی شامل: نوع و وضعیت و زمان انتشار محتوا، شناسه دسته‌بندی، `slug` برای جست‌وجوی سریع، وضعیت و زمان ثبت دیدگاه و پیام، تاریخ بازدید برای نمودار سراسری و نام برچسب برای جست‌وجوی برچسب‌ها.

## مرز داده‌های Growth Path، Auth و DMS

| بخش | مالک داده و روش استفاده |
| --- | --- |
| حساب‌ها و نقش‌ها | Auth مالک حساب، نقش و وضعیت کاربر است. Growth Path شناسه UUID کاربر را برای نویسنده، لایک و ثبت تغییرات نگه می‌دارد. دامنه مجوز کاربر پنل و API مدیریت حساب باید پیش از اتصال تصویب شوند. |
| کتابخانه رسانه و فایل‌های تنظیمات | DMS مالک فایل و متادیتای آن است. Growth Path فقط UUID فایل را در ستون مرتبط ذخیره می‌کند. پیش از انتشار یا تغییر مرجع، وجود فایل، نوع و محدوده دسترسی از DMS بررسی می‌شوند. |
| داشبورد | شمارنده‌ها، نمودارها، پیام‌ها و دیدگاه‌های اخیر از جدول‌های عملیاتی و شمار کاربران پس از اتصال از Auth به دست می‌آیند. فعالیت‌های اخیر از فیلدهای ایجاد، تغییر و بررسی استخراج می‌شوند. |
| خدمات و تنظیمات | خدمات از `ConsultationType` خوانده می‌شوند. در تنظیمات، نام «مسیر رشد» ثابت است. مدل تنظیمات صرفاً فیلدهای چهار تب مصوب را دارد. اعتبارنامه ایمیل متعلق به پیکربندی سرور است. |
| حریم خصوصی پیام‌ها | دسترسی به متن پیام، شماره تماس و یادداشت داخلی محدود به افراد دارای مجوز است. متن و اطلاعات تماس در گزارش عمومی و لاگ برنامه ثبت نمی‌شوند. |

در این طرح جدول مستقل کاربر، فایل، داشبورد، فعالیت یا خدمات تعریف نشده است. مدیریت خدمات، درخواست مشاوره و رزرو در فاز دوم قرار دارند.

## ترتیب پیشنهادی مهاجرت‌ها

1. **مهاجرت اول:** `categories`، `contents` و `contact_messages` برای ذخیره پایدار محتوای مدیریتی و پیام تماس.
2. **تعاملات عمومی:** `comments`، `content_likes` و `content_daily_views` همراه با جزئیات عمومی محتوا، هویت کاربر و تعریف قاعده شمارش بازدید.
3. **تنظیمات پایدار:** `site_settings` پس از تأیید این قابلیت و قرارداد استفاده از فایل‌های DMS. ارسال ایمیل به تصمیم جداگانه درباره زیرساخت نیاز دارد.

## تصمیم‌های نهایی‌شده

- ✅ PostgreSQL به‌عنوان دیتابیس اصلی
- ✅ مدل مشترک `contents` برای ARTICLE/NEWS/VIDEO
- ✅ `slug` یکتا در کل سیستم (نه فقط در هر نوع محتوا)
- ✅ حذف سلسله‌مراتبی (`CASCADE`) برای دیدگاه‌ها، لایک‌ها، بازدیدها و `content_tags` هنگام حذف محتوا
- ✅ حذف محدود (`RESTRICT`) برای دسته‌بندی‌ها و برچسب‌ها که محتوای وابسته دارند
- ✅ Tags و رابطه many-to-many با محتوا از طریق جدول `content_tags`
- ✅ فیلدهای SEO (`seo_title`, `seo_description`) برای هر سه نوع محتوا

## تصمیم‌های باز پیش از پیاده‌سازی

- سیاست ساخت خودکار `slug` از عنوان (transliteration فارسی به لاتین یا دستی)
- تعریف یک بازدید، قاعده شمارش تکراری و منطقه زمانی روز گزارش
- سیاست نگهداری و حذف پیام‌های مراجعین، شرایط ثبت پیام و دامنه دسترسی اعضای پنل
- شیوه انتخاب فایل‌های مجاز، قالب‌های قابل قبول و رفتار DMS هنگام جایگزینی یا حذف فایل ارجاع‌شده
- محاسبه شمارنده‌ها: همیشه از طریق JOIN و COUNT یا نگهداری denormalized counters

## منابع

- [گزارش وضعیت پروژه و گام BE-01](../project-status.md#backlog)
- [سرویس‌های صفحات و مدل مفهومی داده](../services.md)
- [قراردادهای Auth و DMS](../external-services.md)
