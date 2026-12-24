package com.uts.urlshortener.validation;

import com.uts.urlshortener.config.UrlProperties;
import com.uts.urlshortener.exception.ValidationException;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Blocks custom aliases (and generated codes) that collide with application routes
 * or reserved system identifiers. Matching is case-insensitive.
 */
@Component
public class ReservedAliasValidator {

    private static final Set<String> DEFAULT_RESERVED_ALIASES = Set.of(
            "api", "v1", "v2", "auth", "login", "logout", "register", "signup", "signin",
            "refresh", "me", "urls", "url", "links", "link", "redirect", "r", "s", "short",
            "analytics", "stats", "dashboard", "settings", "profile", "account",
            "users", "user", "admin", "administrator", "root", "system", "internal",
            "support", "help", "docs", "doc", "swagger", "swagger-ui", "api-docs", "openapi",
            "actuator", "health", "info", "metrics", "status", "prometheus",
            "error", "errors", "expired", "not-found", "forbidden",
            "terms", "privacy", "about", "contact", "home", "index",
            "static", "assets", "public", "favicon", "robots", "sitemap", "well-known",
            "graphql", "oauth", "oauth2", "sso", "webhook", "webhooks",
            "verify", "reset", "password", "new", "create", "edit", "delete",
            "deactivate", "activate", "qr", "qrcode", "preview", "go", "out",
            "www", "mail", "ftp", "localhost", "null", "undefined", "true", "false"
    );

    private final Set<String> reservedAliases;

    public ReservedAliasValidator(UrlProperties urlProperties) {
        Set<String> combined = new HashSet<>(DEFAULT_RESERVED_ALIASES);
        if (urlProperties != null && urlProperties.getReservedAliases() != null) {
            for (String extra : urlProperties.getReservedAliases()) {
                if (extra != null && !extra.isBlank()) {
                    combined.add(extra.trim().toLowerCase(Locale.ROOT));
                }
            }
        }
        this.reservedAliases = Collections.unmodifiableSet(combined);
    }

    public boolean isReserved(String alias) {
        if (alias == null || alias.isBlank()) {
            return false;
        }
        return reservedAliases.contains(alias.trim().toLowerCase(Locale.ROOT));
    }

    public void validateNotReserved(String alias) {
        if (isReserved(alias)) {
            throw new ValidationException("Alias '" + alias + "' is reserved and cannot be used");
        }
    }

    public Set<String> getReservedAliases() {
        return reservedAliases;
    }
}
