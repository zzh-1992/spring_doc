package com.example.springdoc.service;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

final class CrawlUrlUtil {

    private CrawlUrlUtil() {
    }

    static Optional<URI> tryParseUri(String rawUrl) {
        if (rawUrl == null) {
            return Optional.empty();
        }

        String sanitized = sanitizeUrl(rawUrl);
        if (sanitized.isBlank()) {
            return Optional.empty();
        }

        try {
            return Optional.of(URI.create(stripFragment(sanitized)));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    static String sanitizeUrl(String rawUrl) {
        if (rawUrl == null) {
            return "";
        }

        String url = stripFragment(rawUrl.trim());
        if (url.isBlank()) {
            return "";
        }

        int schemeIdx = url.indexOf("://");
        if (schemeIdx <= 0) {
            return "";
        }

        int authorityStart = schemeIdx + 3;
        int pathStart = url.indexOf('/', authorityStart);
        if (pathStart < 0) {
            return trimIllegalSuffix(url);
        }

        String base = url.substring(0, pathStart);
        String remainder = url.substring(pathStart);
        return base + trimIllegalSuffix(remainder);
    }

    private static String trimIllegalSuffix(String value) {
        int cut = value.length();
        for (int index = 0; index < value.length(); index++) {
            if (isIllegalUriCharacter(value.charAt(index))) {
                cut = index;
                break;
            }
        }

        String trimmed = value.substring(0, cut);
        if (trimmed.isEmpty() && value.startsWith("/")) {
            return "/";
        }
        return trimmed;
    }

    private static boolean isIllegalUriCharacter(char character) {
        return character <= ' '
                || character == '"'
                || character == '\''
                || character == '<'
                || character == '>'
                || character == '['
                || character == ']'
                || character == '{'
                || character == '}'
                || character == '|'
                || character == '\\'
                || character == '^'
                || character == '`';
    }

    static String canonicalize(URI uri) {
        String path = uri.getPath();
        if (path == null || path.isBlank()) {
            path = "/";
        }
        if (path.endsWith("/")) {
            path = path + "index.html";
        }
        return uri.getScheme() + "://" + uri.getHost() + path;
    }

    static String canonicalize(String url) {
        return tryParseUri(url)
                .map(CrawlUrlUtil::canonicalize)
                .orElseThrow(() -> new IllegalArgumentException("Invalid URL: " + url));
    }

    static String stripFragment(String url) {
        int hash = url.indexOf('#');
        return hash >= 0 ? url.substring(0, hash) : url;
    }

    static List<String> urlVariants(String url) {
        String normalized = sanitizeUrl(url);
        if (normalized.isBlank()) {
            return List.of();
        }

        Set<String> variants = new LinkedHashSet<>();
        variants.add(normalized);
        tryParseUri(normalized).ifPresent(uri -> variants.add(canonicalize(uri)));

        if (normalized.endsWith("/index.html")) {
            String base = normalized.substring(0, normalized.length() - "/index.html".length());
            variants.add(base + "/");
            if (!base.isEmpty()) {
                variants.add(base);
            }
        } else if (normalized.endsWith("/")) {
            String base = normalized.substring(0, normalized.length() - 1);
            variants.add(normalized + "index.html");
            if (!base.isEmpty()) {
                variants.add(base);
            }
        }

        return new ArrayList<>(variants);
    }
}
