package com.uts.urlshortener.util;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/**
 * Sanitizes click metadata, derives browser/device categories, and hashes client IPs
 * so raw IP addresses are never persisted in the analytics store.
 */
public final class ClickMetadataParser {

    public static final String DIRECT_REFERRER = "Direct";
    public static final String UNKNOWN = "Unknown";
    private static final int MAX_REFERRER_LENGTH = 2048;
    private static final int MAX_USER_AGENT_LENGTH = 512;
    private static final int MAX_REFERRER_DOMAIN_LENGTH = 255;

    private ClickMetadataParser() {
    }

    public static String sanitizeReferrer(String rawReferrer) {
        return sanitizeAndTruncate(rawReferrer, MAX_REFERRER_LENGTH);
    }

    public static String extractReferrerDomain(String rawReferrer) {
        String cleaned = sanitizeReferrer(rawReferrer);
        if (cleaned == null) {
            return DIRECT_REFERRER;
        }
        try {
            URI uri = new URI(cleaned);
            String host = uri.getHost();
            if (host == null || host.isBlank()) {
                return DIRECT_REFERRER;
            }
            String lower = host.toLowerCase(Locale.ROOT);
            if (lower.startsWith("www.")) {
                lower = lower.substring(4);
            }
            return lower.length() > MAX_REFERRER_DOMAIN_LENGTH
                    ? lower.substring(0, MAX_REFERRER_DOMAIN_LENGTH)
                    : lower;
        } catch (URISyntaxException ex) {
            return DIRECT_REFERRER;
        }
    }

    public static String sanitizeUserAgent(String rawUserAgent) {
        return sanitizeAndTruncate(rawUserAgent, MAX_USER_AGENT_LENGTH);
    }

    public static String parseBrowser(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return UNKNOWN;
        }
        String lower = userAgent.toLowerCase(Locale.ROOT);
        if (isBot(lower)) {
            return "Bot";
        }
        if (lower.contains("edg/") || lower.contains("edge/")) {
            return "Edge";
        }
        if (lower.contains("opr/") || lower.contains("opera")) {
            return "Opera";
        }
        if (lower.contains("chrome/") || lower.contains("crios/")) {
            return "Chrome";
        }
        if (lower.contains("firefox/") || lower.contains("fxios/")) {
            return "Firefox";
        }
        if (lower.contains("safari/")) {
            return "Safari";
        }
        return "Other";
    }

    public static String parseDeviceType(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return UNKNOWN;
        }
        String lower = userAgent.toLowerCase(Locale.ROOT);
        if (isBot(lower)) {
            return "Bot";
        }
        if (lower.contains("ipad") || lower.contains("tablet") || lower.contains("playbook")
                || (lower.contains("android") && !lower.contains("mobile"))) {
            return "Tablet";
        }
        if (lower.contains("mobi") || lower.contains("iphone") || lower.contains("ipod")
                || lower.contains("windows phone") || lower.contains("android")) {
            return "Mobile";
        }
        return "Desktop";
    }

    public static String hashIpAddress(String clientIp, String salt) {
        if (clientIp == null || clientIp.isBlank()) {
            return null;
        }
        String effectiveSalt = salt != null ? salt : "";
        return TokenHashUtil.sha256Hex(effectiveSalt + ":" + clientIp.trim());
    }

    private static boolean isBot(String lowerUserAgent) {
        return lowerUserAgent.contains("bot")
                || lowerUserAgent.contains("crawler")
                || lowerUserAgent.contains("spider")
                || lowerUserAgent.contains("curl/")
                || lowerUserAgent.contains("wget/");
    }

    private static String sanitizeAndTruncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        StringBuilder cleaned = new StringBuilder(Math.min(value.length(), maxLength));
        for (int i = 0; i < value.length() && cleaned.length() < maxLength; i++) {
            char ch = value.charAt(i);
            if (ch >= 0x20 && ch != 0x7F) {
                cleaned.append(ch);
            }
        }
        String trimmed = cleaned.toString().trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
