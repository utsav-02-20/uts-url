package com.uts.urlshortener.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.Objects;

/**
 * Persistent click analytics record linked to a {@link ShortUrl}.
 * Raw client IP addresses are never stored; only a salted SHA-256 hash is kept.
 */
@Entity
@Table(
        name = "click_events",
        indexes = {
                @Index(name = "idx_click_events_url_clicked", columnList = "short_url_id, clicked_at"),
                @Index(name = "idx_click_events_url_referrer", columnList = "short_url_id, referrer_domain"),
                @Index(name = "idx_click_events_url_browser", columnList = "short_url_id, browser"),
                @Index(name = "idx_click_events_url_device", columnList = "short_url_id, device_type")
        }
)
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = "shortUrl")
public class ClickEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "short_url_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_click_events_short_url")
    )
    private ShortUrl shortUrl;

    @Column(name = "clicked_at", nullable = false)
    private Instant clickedAt;

    @Column(name = "referrer", length = 2048)
    private String referrer;

    @Column(name = "referrer_domain", length = 255)
    private String referrerDomain;

    @Column(name = "user_agent", length = 512)
    private String userAgent;

    @Column(name = "browser", nullable = false, length = 50)
    @Builder.Default
    private String browser = "Unknown";

    @Column(name = "device_type", nullable = false, length = 30)
    @Builder.Default
    private String deviceType = "Unknown";

    @Column(name = "ip_hash", length = 64)
    private String ipHash;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ClickEvent other)) {
            return false;
        }
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
