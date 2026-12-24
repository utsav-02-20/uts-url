ALTER TABLE short_urls
    ADD COLUMN idempotency_key VARCHAR(128) NULL AFTER deleted_at,
    ADD COLUMN idempotency_request_hash VARCHAR(64) NULL AFTER idempotency_key,
    ADD CONSTRAINT uk_short_urls_user_idempotency UNIQUE (user_id, idempotency_key);
