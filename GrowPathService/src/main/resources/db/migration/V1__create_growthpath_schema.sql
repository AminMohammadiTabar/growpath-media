-- Growth Path database baseline
-- PostgreSQL 14+
-- Canonical Flyway migration for the original V1 schema.

-- =========================================
-- جدول دسته‌بندی‌ها
-- =========================================
CREATE TABLE categories (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE categories IS 'دسته‌بندی مقالات، اخبار و ویدئوها';
COMMENT ON COLUMN categories.name IS 'نام یکتا دسته‌بندی پس از trim فاصله‌ها';

-- =========================================
-- جدول برچسب‌ها
-- =========================================
CREATE TABLE tags (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE tags IS 'برچسب‌های مقالات و محتوا';
COMMENT ON COLUMN tags.name IS 'نام یکتا برچسب پس از trim فاصله‌ها';

CREATE INDEX idx_tags_name ON tags(name);

-- =========================================
-- جدول محتوا (مقالات، اخبار، ویدئوها)
-- =========================================
CREATE TABLE contents (
    id BIGSERIAL PRIMARY KEY,
    category_id BIGINT NOT NULL,
    content_type VARCHAR(20) NOT NULL CHECK (content_type IN ('ARTICLE', 'NEWS', 'VIDEO')),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    title VARCHAR(200) NOT NULL,
    slug VARCHAR(250) NOT NULL UNIQUE,
    summary TEXT,
    body TEXT,
    seo_title VARCHAR(70),
    seo_description VARCHAR(160),
    cover_document_id UUID,
    video_document_id UUID,
    duration_seconds INTEGER CHECK (duration_seconds IS NULL OR duration_seconds >= 0),
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by UUID,
    updated_by UUID,

    CONSTRAINT fk_contents_category FOREIGN KEY (category_id)
        REFERENCES categories(id) ON DELETE RESTRICT
);

COMMENT ON TABLE contents IS 'جدول مشترک مقالات، اخبار و ویدئوها';
COMMENT ON COLUMN contents.content_type IS 'نوع محتوا: ARTICLE, NEWS یا VIDEO';
COMMENT ON COLUMN contents.status IS 'وضعیت: DRAFT (پیش‌نویس), PUBLISHED (منتشرشده), ARCHIVED (بایگانی‌شده)';
COMMENT ON COLUMN contents.slug IS 'نشانی یکتا برای URL عمومی';
COMMENT ON COLUMN contents.body IS 'متن کامل برای ARTICLE و NEWS؛ توضیحات اختیاری برای VIDEO';
COMMENT ON COLUMN contents.cover_document_id IS 'شناسه فایل کاور در DMS';
COMMENT ON COLUMN contents.video_document_id IS 'شناسه فایل ویدئو در DMS';
COMMENT ON COLUMN contents.duration_seconds IS 'مدت ویدئو به ثانیه';
COMMENT ON COLUMN contents.published_at IS 'زمان اولین انتشار؛ NULL برای محتوای منتشرنشده';
COMMENT ON COLUMN contents.created_by IS 'شناسه کاربر ایجادکننده از Auth';
COMMENT ON COLUMN contents.updated_by IS 'شناسه کاربر آخرین تغییردهنده از Auth';

CREATE INDEX idx_contents_category ON contents(category_id);
CREATE INDEX idx_contents_type_status ON contents(content_type, status);
CREATE INDEX idx_contents_status_published ON contents(status, published_at DESC);
CREATE INDEX idx_contents_slug ON contents(slug);

-- =========================================
-- جدول رابطه محتوا و برچسب (many-to-many)
-- =========================================
CREATE TABLE content_tags (
    content_id BIGINT NOT NULL,
    tag_id BIGINT NOT NULL,

    PRIMARY KEY (content_id, tag_id),
    CONSTRAINT fk_content_tags_content FOREIGN KEY (content_id)
        REFERENCES contents(id) ON DELETE CASCADE,
    CONSTRAINT fk_content_tags_tag FOREIGN KEY (tag_id)
        REFERENCES tags(id) ON DELETE RESTRICT
);

COMMENT ON TABLE content_tags IS 'رابطه many-to-many بین محتوا و برچسب‌ها';

CREATE INDEX idx_content_tags_tag ON content_tags(tag_id);

-- =========================================
-- جدول دیدگاه‌ها
-- =========================================
CREATE TABLE comments (
    id BIGSERIAL PRIMARY KEY,
    content_id BIGINT NOT NULL,
    author_user_id UUID NOT NULL,
    body TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    moderated_at TIMESTAMPTZ,
    moderated_by UUID,

    CONSTRAINT fk_comments_content FOREIGN KEY (content_id)
        REFERENCES contents(id) ON DELETE CASCADE
);

COMMENT ON TABLE comments IS 'دیدگاه‌های کاربران روی محتوا';
COMMENT ON COLUMN comments.author_user_id IS 'شناسه کاربر نویسنده از Auth';
COMMENT ON COLUMN comments.status IS 'وضعیت: PENDING (در انتظار), APPROVED (تأییدشده), REJECTED (ردشده)';
COMMENT ON COLUMN comments.moderated_at IS 'زمان بررسی توسط مدیر';
COMMENT ON COLUMN comments.moderated_by IS 'شناسه مدیر بررسی‌کننده از Auth';

CREATE INDEX idx_comments_content ON comments(content_id);
CREATE INDEX idx_comments_status_created ON comments(status, created_at DESC);

-- =========================================
-- جدول لایک‌ها
-- =========================================
CREATE TABLE content_likes (
    content_id BIGINT NOT NULL,
    user_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (content_id, user_id),
    CONSTRAINT fk_content_likes_content FOREIGN KEY (content_id)
        REFERENCES contents(id) ON DELETE CASCADE
);

COMMENT ON TABLE content_likes IS 'لایک‌های کاربران روی محتوا';
COMMENT ON COLUMN content_likes.user_id IS 'شناسه کاربر لایک‌کننده از Auth';

CREATE INDEX idx_content_likes_user ON content_likes(user_id);

-- =========================================
-- جدول شمارنده بازدیدهای روزانه
-- =========================================
CREATE TABLE content_daily_views (
    content_id BIGINT NOT NULL,
    view_date DATE NOT NULL,
    view_count BIGINT NOT NULL DEFAULT 0 CHECK (view_count >= 0),

    PRIMARY KEY (content_id, view_date),
    CONSTRAINT fk_content_daily_views_content FOREIGN KEY (content_id)
        REFERENCES contents(id) ON DELETE CASCADE
);

COMMENT ON TABLE content_daily_views IS 'شمارنده بازدیدهای روزانه هر محتوا';
COMMENT ON COLUMN content_daily_views.view_count IS 'تعداد بازدیدها در این روز';

CREATE INDEX idx_content_daily_views_date ON content_daily_views(view_date DESC);

-- =========================================
-- جدول پیام‌های تماس
-- =========================================
CREATE TABLE contact_messages (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    phone_number VARCHAR(20) NOT NULL,
    email VARCHAR(100),
    subject_code VARCHAR(50) NOT NULL,
    body TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'NEW' CHECK (status IN ('NEW', 'IN_PROGRESS', 'RESOLVED')),
    admin_note VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by UUID
);

COMMENT ON TABLE contact_messages IS 'پیام‌های مراجعین از فرم تماس عمومی';
COMMENT ON COLUMN contact_messages.subject_code IS 'کد موضوع از ConsultationType یا OTHER';
COMMENT ON COLUMN contact_messages.status IS 'وضعیت: NEW (جدید), IN_PROGRESS (در حال بررسی), RESOLVED (حل‌شده)';
COMMENT ON COLUMN contact_messages.admin_note IS 'یادداشت داخلی مدیر، حداکثر 1000 نویسه';
COMMENT ON COLUMN contact_messages.updated_by IS 'شناسه مدیر آخرین تغییردهنده از Auth';

CREATE INDEX idx_contact_messages_status_created ON contact_messages(status, created_at DESC);

-- =========================================
-- جدول تنظیمات سایت
-- =========================================
CREATE TABLE site_settings (
    id SMALLINT PRIMARY KEY CHECK (id = 1),
    logo_document_id UUID,
    favicon_document_id UUID,
    banner_document_id UUID,
    primary_color VARCHAR(7) CHECK (primary_color ~ '^#[0-9A-Fa-f]{6}$'),
    secondary_color VARCHAR(7) CHECK (secondary_color ~ '^#[0-9A-Fa-f]{6}$'),
    accent_color VARCHAR(7) CHECK (accent_color ~ '^#[0-9A-Fa-f]{6}$'),
    contact_phone VARCHAR(20),
    contact_email VARCHAR(100),
    contact_address TEXT,
    whatsapp_url TEXT,
    telegram_url TEXT,
    instagram_url TEXT,
    contact_email_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    contact_recipient_email VARCHAR(100),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by UUID
);

COMMENT ON TABLE site_settings IS 'تنظیمات سراسری سایت (فقط یک ردیف با id=1)';
COMMENT ON COLUMN site_settings.primary_color IS 'رنگ اصلی به فرمت #RRGGBB';
COMMENT ON COLUMN site_settings.contact_email_enabled IS 'فعال‌سازی ارسال ایمیل برای پیام‌های تماس';
COMMENT ON COLUMN site_settings.contact_recipient_email IS 'ایمیل گیرنده اعلان‌های پیام تماس';
COMMENT ON COLUMN site_settings.updated_by IS 'شناسه مدیر آخرین تغییردهنده از Auth';

-- =========================================
-- ایجاد ردیف پیش‌فرض تنظیمات
-- =========================================
INSERT INTO site_settings (id) VALUES (1);

-- =========================================
-- Trigger برای به‌روزرسانی خودکار updated_at
-- =========================================
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trigger_contents_updated_at
    BEFORE UPDATE ON contents
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER trigger_contact_messages_updated_at
    BEFORE UPDATE ON contact_messages
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER trigger_site_settings_updated_at
    BEFORE UPDATE ON site_settings
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();
