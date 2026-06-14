package com.example.springdoc.service;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Service;

import java.net.URI;

@Service
public class WebPageTitleService {

    public String resolveTitle(URI uri, String userTitle) {
        if (userTitle != null && !userTitle.isBlank()) {
            return userTitle.trim();
        }

        try {
            return extractFromHtml(uri.toString());
        } catch (Exception ignored) {
            return deriveTitleFromUrl(uri);
        }
    }

    String extractFromHtml(String url) throws Exception {
        Document document = WebPageFetcher.fetch(url);

        String pageTitle = cleanPageTitle(document.title());
        if (isMeaningful(pageTitle)) {
            return pageTitle;
        }

        Element heading = document.selectFirst("main h1, article h1, .content h1, #content h1, h1");
        if (heading != null) {
            String h1 = heading.text().trim();
            if (isMeaningful(h1)) {
                return h1;
            }
        }

        throw new IllegalStateException("No meaningful title found in page content");
    }

    String cleanPageTitle(String rawTitle) {
        if (rawTitle == null) {
            return "";
        }

        String title = rawTitle.trim();
        if (title.isBlank()) {
            return "";
        }

        int separator = title.indexOf(" :: ");
        if (separator > 0) {
            String leading = title.substring(0, separator).trim();
            String trailing = title.substring(separator + 4).trim();
            if (leading.equalsIgnoreCase(trailing)) {
                return leading;
            }
            return leading + " · " + trailing;
        }

        int dashSeparator = title.lastIndexOf(" - ");
        if (dashSeparator > 0) {
            return title.substring(0, dashSeparator).trim();
        }

        return title;
    }

    String deriveTitleFromUrl(URI uri) {
        String path = uri.getPath();
        if (path == null || path.isBlank() || "/".equals(path)) {
            return uri.getHost() != null ? uri.getHost() : uri.toString();
        }

        String fileName = fileName(path);
        if (!isGenericFileName(fileName)) {
            return humanizeSegment(stripHtmlExtension(fileName));
        }

        String parentSegment = parentSegment(path);
        if (parentSegment != null) {
            return humanizeSegment(parentSegment);
        }

        return uri.getHost() != null ? uri.getHost() : stripHtmlExtension(fileName);
    }

    private String parentSegment(String path) {
        String normalized = path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
        int slash = normalized.lastIndexOf('/');
        if (slash <= 0) {
            return null;
        }

        String parentPath = normalized.substring(0, slash);
        int parentSlash = parentPath.lastIndexOf('/');
        String segment = parentSlash >= 0
                ? parentPath.substring(parentSlash + 1)
                : parentPath;

        return segment.isBlank() ? null : segment;
    }

    private String fileName(String path) {
        String normalized = path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
        int slash = normalized.lastIndexOf('/');
        return slash >= 0 ? normalized.substring(slash + 1) : normalized;
    }

    private boolean isGenericFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return true;
        }
        String lower = fileName.toLowerCase();
        return "index.html".equals(lower) || "index.htm".equals(lower) || "default.html".equals(lower);
    }

    private String stripHtmlExtension(String value) {
        String lower = value.toLowerCase();
        if (lower.endsWith(".html")) {
            return value.substring(0, value.length() - 5);
        }
        if (lower.endsWith(".htm")) {
            return value.substring(0, value.length() - 4);
        }
        return value;
    }

    private String humanizeSegment(String value) {
        return stripHtmlExtension(value).replace('-', ' ').replace('_', ' ').trim();
    }

    private boolean isMeaningful(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        String lower = value.toLowerCase();
        return !lower.equals("index")
                && !lower.equals("index.html")
                && !lower.equals("home")
                && !lower.equals("documentation");
    }
}
