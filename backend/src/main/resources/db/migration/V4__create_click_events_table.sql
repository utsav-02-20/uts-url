CREATE TABLE click_events (
    id BIGINT NOT NULL AUTO_INCREMENT,
    short_url_id BIGINT NOT NULL,
    clicked_at TIMESTAMP(6) NOT NULL,
    referrer VARCHAR(2048) NULL,
    referrer_domain VARCHAR(255) NULL,
    user_agent VARCHAR(512) NULL,
    browser VARCHAR(50) NOT NULL DEFAULT 'Unknown',
    device_type VARCHAR(30) NOT NULL DEFAULT 'Unknown',
    ip_hash VARCHAR(64) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_click_events PRIMARY KEY (id),
    CONSTRAINT fk_click_events_short_url FOREIGN KEY (short_url_id) REFERENCES short_urls (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE INDEX idx_click_events_url_clicked ON click_events (short_url_id, clicked_at);
CREATE INDEX idx_click_events_url_referrer ON click_events (short_url_id, referrer_domain);
CREATE INDEX idx_click_events_url_browser ON click_events (short_url_id, browser);
CREATE INDEX idx_click_events_url_device ON click_events (short_url_id, device_type);
