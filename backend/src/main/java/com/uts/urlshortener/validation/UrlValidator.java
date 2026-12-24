package com.uts.urlshortener.validation;

import com.uts.urlshortener.config.UrlProperties;
import com.uts.urlshortener.exception.ValidationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Validates target URLs, optional custom aliases, and expiration timestamps.
 */
@Component
public class UrlValidator {

    private static final Set<String> ALLOWED_SCHEMES = Set.of("http", "https");
    private static final Pattern ALIAS_PATTERN = Pattern.compile("^[A-Za-z0-9](?:[A-Za-z0-9_-]*[A-Za-z0-9])?$");
    private static final Pattern DNS_LABEL_PATTERN = Pattern.compile("^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$");
    private static final Pattern TLD_PATTERN = Pattern.compile("^(?:[a-z]{2,63}|xn--[a-z0-9-]{2,59})$");
    private static final Pattern IPV4_PATTERN = Pattern.compile(
            "^(?:25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)(?:\\.(?:25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)){3}$"
    );

    private final UrlNormalizationService normalizationService;
    private final ReservedAliasValidator reservedAliasValidator;
    private final UrlProperties urlProperties;
    private final String appHost;
    private final int appEffectivePort;
    private final boolean appUsesDefaultPort;
    private final String appBasePath;
    private final Clock clock;

    @Autowired
    public UrlValidator(
            UrlNormalizationService normalizationService,
            ReservedAliasValidator reservedAliasValidator,
            UrlProperties urlProperties,
            @Value("${app.base-url:http://localhost:8080}") String appBaseUrl
    ) {
        this(normalizationService, reservedAliasValidator, urlProperties, appBaseUrl, Clock.systemUTC());
    }

    public UrlValidator(
            UrlNormalizationService normalizationService,
            ReservedAliasValidator reservedAliasValidator,
            UrlProperties urlProperties,
            String appBaseUrl,
            Clock clock
    ) {
        this.normalizationService = normalizationService;
        this.reservedAliasValidator = reservedAliasValidator;
        this.urlProperties = urlProperties;
        this.clock = clock;

        URI baseUri = parseAppBaseUrl(appBaseUrl);
        this.appHost = baseUri.getHost().toLowerCase(Locale.ROOT);
        this.appEffectivePort = effectivePort(baseUri.getScheme().toLowerCase(Locale.ROOT), baseUri.getPort());
        this.appUsesDefaultPort = isDefaultPort(baseUri.getScheme().toLowerCase(Locale.ROOT), baseUri.getPort());
        this.appBasePath = normalizeBasePath(baseUri.getRawPath());
    }

    public String validateAndNormalizeUrl(String rawUrl) {
        String normalized = normalizationService.normalizeUrl(rawUrl);

        if (normalized.length() > urlProperties.getMaxOriginalUrlLength()) {
            throw new ValidationException(
                    "URL must not exceed " + urlProperties.getMaxOriginalUrlLength() + " characters"
            );
        }

        URI uri = normalizationService.parseUri(normalized);
        if (!uri.isAbsolute() || uri.isOpaque()) {
            throw new ValidationException("URL must be an absolute HTTP or HTTPS URL");
        }

        String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
        if (!ALLOWED_SCHEMES.contains(scheme)) {
            throw new ValidationException("Only HTTP and HTTPS URLs are allowed");
        }

        if (uri.getRawUserInfo() != null) {
            throw new ValidationException("URLs containing embedded credentials are not allowed");
        }

        validatePort(uri.getPort());
        String host = validateHost(uri.getHost());
        rejectSelfShortening(scheme, host, uri.getPort(), uri.getRawPath());

        return normalized;
    }

    public String validateCustomAlias(String rawAlias) {
        String alias = normalizationService.normalizeAlias(rawAlias);
        if (alias == null) {
            return null;
        }

        int minLength = urlProperties.getCustomAliasMinLength();
        int maxLength = urlProperties.getCustomAliasMaxLength();
        if (alias.length() < minLength || alias.length() > maxLength) {
            throw new ValidationException(
                    "Custom alias must be between " + minLength + " and " + maxLength + " characters"
            );
        }

        if (!ALIAS_PATTERN.matcher(alias).matches()) {
            throw new ValidationException(
                    "Custom alias may only contain letters, digits, hyphens, and underscores, "
                            + "and must start and end with a letter or digit"
            );
        }

        reservedAliasValidator.validateNotReserved(alias);
        return alias;
    }

    public Instant validateExpiration(Instant expiresAt) {
        if (expiresAt == null) {
            return null;
        }

        Instant now = clock.instant();
        if (!expiresAt.isAfter(now)) {
            throw new ValidationException("Expiration timestamp must be in the future");
        }

        Instant maxAllowed = now.plus(urlProperties.getMaxExpiration());
        if (expiresAt.isAfter(maxAllowed)) {
            throw new ValidationException("Expiration timestamp exceeds the maximum allowed duration");
        }

        return expiresAt;
    }

    private String validateHost(String rawHost) {
        if (rawHost == null || rawHost.isBlank()) {
            throw new ValidationException("URL must include a valid hostname");
        }

        String host = rawHost.toLowerCase(Locale.ROOT);
        if ("localhost".equals(host) || IPV4_PATTERN.matcher(host).matches() || isBracketedIpv6(host)) {
            return host;
        }

        if (host.length() > 253 || host.startsWith(".") || host.endsWith(".") || host.contains("..")) {
            throw new ValidationException("URL contains a malformed hostname");
        }

        String[] labels = host.split("\\.");
        if (labels.length < 2) {
            throw new ValidationException("URL must include a valid domain name");
        }

        for (String label : labels) {
            if (!DNS_LABEL_PATTERN.matcher(label).matches()) {
                throw new ValidationException("URL contains a malformed hostname");
            }
        }

        String tld = labels[labels.length - 1];
        if (!TLD_PATTERN.matcher(tld).matches()) {
            throw new ValidationException("URL contains an invalid top-level domain");
        }

        return host;
    }

    private void validatePort(int port) {
        if (port != -1 && (port < 1 || port > 65535)) {
            throw new ValidationException("URL contains an invalid port number");
        }
    }

    private void rejectSelfShortening(String scheme, String host, int port, String rawPath) {
        if (!host.equals(appHost)) {
            return;
        }

        boolean targetUsesDefaultPort = isDefaultPort(scheme, port);
        boolean portMatches = effectivePort(scheme, port) == appEffectivePort
                || (appUsesDefaultPort && targetUsesDefaultPort);
        if (!portMatches) {
            return;
        }

        String targetPath = (rawPath == null || rawPath.isEmpty()) ? "/" : rawPath;
        boolean pathUnderApp = "/".equals(appBasePath)
                || targetPath.equals(appBasePath)
                || targetPath.startsWith(appBasePath + "/");

        if (pathUnderApp) {
            throw new ValidationException("Shortening the application's own URLs is not allowed");
        }
    }

    private boolean isBracketedIpv6(String host) {
        return host.startsWith("[") && host.endsWith("]") && host.length() > 2 && host.contains(":");
    }

    private URI parseAppBaseUrl(String appBaseUrl) {
        if (appBaseUrl == null || appBaseUrl.isBlank()) {
            throw new IllegalArgumentException("app.base-url must not be blank");
        }
        try {
            URI uri = new URI(appBaseUrl.trim());
            if (!uri.isAbsolute() || uri.getScheme() == null || uri.getHost() == null) {
                throw new IllegalArgumentException("app.base-url must be an absolute HTTP or HTTPS URL");
            }
            String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
            if (!ALLOWED_SCHEMES.contains(scheme)) {
                throw new IllegalArgumentException("app.base-url must use http or https scheme");
            }
            return uri;
        } catch (URISyntaxException ex) {
            throw new IllegalArgumentException("app.base-url is not a valid URI: " + appBaseUrl, ex);
        }
    }

    private int effectivePort(String scheme, int port) {
        if (port != -1) {
            return port;
        }
        return "https".equals(scheme) ? 443 : 80;
    }

    private boolean isDefaultPort(String scheme, int port) {
        return port == -1 || ("http".equals(scheme) && port == 80) || ("https".equals(scheme) && port == 443);
    }

    private String normalizeBasePath(String rawPath) {
        if (rawPath == null || rawPath.isBlank() || "/".equals(rawPath)) {
            return "/";
        }
        String trimmed = rawPath.endsWith("/") ? rawPath.substring(0, rawPath.length() - 1) : rawPath;
        return trimmed.isEmpty() ? "/" : trimmed;
    }
}
