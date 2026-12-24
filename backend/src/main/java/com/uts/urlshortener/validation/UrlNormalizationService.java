package com.uts.urlshortener.validation;

import com.uts.urlshortener.exception.ValidationException;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/**
 * Trims and canonically normalizes HTTP/HTTPS URLs and optional custom aliases
 * without corrupting percent-encoding or altering short-code case sensitivity.
 */
@Service
public class UrlNormalizationService {

    public String normalizeUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new ValidationException("URL must not be blank");
        }

        String trimmed = rawUrl.trim();
        rejectControlCharactersAndWhitespace(trimmed);

        URI uri = parseUri(trimmed);
        String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(Locale.ROOT) : null;
        String host = uri.getHost() != null ? uri.getHost().toLowerCase(Locale.ROOT) : null;

        if (scheme == null || host == null) {
            return trimmed;
        }

        int port = uri.getPort();
        boolean isDefaultPort = ("http".equals(scheme) && port == 80)
                || ("https".equals(scheme) && port == 443);

        StringBuilder normalized = new StringBuilder(trimmed.length() + 1);
        normalized.append(scheme).append("://");

        if (uri.getRawUserInfo() != null) {
            normalized.append(uri.getRawUserInfo()).append('@');
        }

        normalized.append(host);
        if (port != -1 && !isDefaultPort) {
            normalized.append(':').append(port);
        }

        String rawPath = uri.getRawPath();
        normalized.append(rawPath == null || rawPath.isEmpty() ? "/" : rawPath);

        if (uri.getRawQuery() != null) {
            normalized.append('?').append(uri.getRawQuery());
        }

        if (uri.getRawFragment() != null) {
            normalized.append('#').append(uri.getRawFragment());
        }

        String result = normalized.toString();
        parseUri(result);
        return result;
    }

    public String normalizeAlias(String rawAlias) {
        if (rawAlias == null) {
            return null;
        }
        String trimmed = rawAlias.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public URI parseUri(String value) {
        try {
            return new URI(value);
        } catch (URISyntaxException ex) {
            throw new ValidationException("URL has invalid URI syntax");
        }
    }

    private void rejectControlCharactersAndWhitespace(String value) {
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch <= 0x1F || ch == 0x7F || Character.isWhitespace(ch)) {
                throw new ValidationException("URL must not contain whitespace or control characters");
            }
        }
    }
}
