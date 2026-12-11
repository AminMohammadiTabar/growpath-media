ALTER TABLE contents
    ALTER COLUMN seo_title TYPE VARCHAR(120),
    ALTER COLUMN seo_description TYPE VARCHAR(300),
    ADD CONSTRAINT ck_contents_published_ready CHECK (
        status <> 'PUBLISHED' OR
        (published_at IS NOT NULL AND (content_type <> 'VIDEO' OR video_document_id IS NOT NULL))
    );

ALTER TABLE contact_messages
    ALTER COLUMN email TYPE VARCHAR(320);

ALTER TABLE site_settings
    ALTER COLUMN contact_phone TYPE VARCHAR(24),
    ALTER COLUMN contact_email TYPE VARCHAR(320),
    ALTER COLUMN contact_recipient_email TYPE VARCHAR(320),
    ADD CONSTRAINT ck_site_settings_notification_recipient CHECK (
        NOT contact_email_enabled OR (
            contact_recipient_email IS NOT NULL
            AND contact_recipient_email ~ '^[A-Za-z0-9.!#$%&''*+/=?^_`{|}~-]+@[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?([.][A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*$'
        )
    );

-- Match the Persian letter and zero-width non-joiner normalization used by the UI.
CREATE FUNCTION growthpath_search_text(value text)
RETURNS text
LANGUAGE sql
IMMUTABLE
RETURN lower(translate(btrim(coalesce(value, '')), U&'يىك\200C', 'ییک'));
