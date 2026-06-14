package com.example.springdoc.service;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class WebContentExtractor {

    static final int MAX_RETRIES = 3;
    static final int MAX_ATTEMPTS = MAX_RETRIES + 1;

    private static final String CONTENT_ROOT_SELECTOR = String.join(", ",
            "#doc-content",
            "main",
            "article",
            "[role='main']",
            ".TRS_Editor",
            "#zoom",
            ".article-content",
            ".detail-content",
            ".content-main",
            ".zwnr",
            ".wzcon",
            ".xxgk_content",
            ".contents",
            ".content",
            "#content",
            ".textblock"
    );

    private static final String CONTENT_BLOCK_SELECTOR = String.join(", ",
            ".headertitle",
            ".titlearea",
            ".textblock",
            ".TRS_Editor",
            ".contents",
            "table",
            "dl",
            "ul",
            "ol",
            "pre",
            "code",
            "p",
            "h1",
            "h2",
            "h3",
            "h4",
            "h5",
            "h6"
    );

    public List<org.springframework.ai.document.Document> extract(URI uri) {
        String source = uri.toString();
        RuntimeException lastError = null;

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return extractAttempt(source);
            } catch (RuntimeException ex) {
                lastError = ex;
                if (attempt < MAX_ATTEMPTS) {
                    notifyRetry(source, attempt, MAX_RETRIES, ex.getMessage());
                    sleepQuietly(backoffMs(attempt));
                }
            }
        }

        throw lastError != null
                ? new IllegalStateException(
                "Failed to read HTML resource after " + MAX_RETRIES + " retries: " + lastError.getMessage(),
                lastError)
                : new IllegalStateException("Failed to read HTML resource after " + MAX_RETRIES + " retries");
    }

    private List<org.springframework.ai.document.Document> extractAttempt(String source) {
        Document html = fetchDocument(source);
        html.select("script, style, noscript, svg, iframe").remove();
        html.select("#side-nav, #nav-tree, #nav-sync, #MSearchSelectWindow, #MSearchResultsWindow").remove();

        String text = extractVisibleText(html);
        if (text.isBlank()) {
            throw new IllegalStateException("Failed to read HTML resource: no extractable text");
        }

        List<org.springframework.ai.document.Document> documents = List.of(
                new org.springframework.ai.document.Document(text)
        );
        if (isSubstantial(documents)) {
            return documents;
        }

        throw new IllegalStateException("Failed to read HTML resource: insufficient content extracted");
    }

    private Document fetchDocument(String source) {
        try {
            return WebPageFetcher.fetch(source);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read HTML resource", ex);
        } catch (IllegalStateException ex) {
            throw ex;
        }
    }

    static String extractVisibleText(Document html) {
        Set<String> parts = new LinkedHashSet<>();
        if (!html.title().isBlank()) {
            parts.add(html.title().trim());
        }

        Element contentRoot = selectBestContentRoot(html);
        if (contentRoot != null) {
            appendVisibleTextStatic(parts, contentRoot.select(CONTENT_BLOCK_SELECTOR));
            if (parts.size() <= 1) {
                String bodyText = contentRoot.text().replaceAll("\\s+", " ").trim();
                if (!bodyText.isBlank() && !isBoilerplateStatic(bodyText)) {
                    parts.add(bodyText);
                }
            }
        }

        if (combinedLength(parts) < 30) {
            appendVisibleTextStatic(parts, html.select(".paragraph, .textblock, .contents, .navpath, #projectname, h3, p"));
        }

        return String.join("\n\n", parts).trim();
    }

    String extractFromMarkup(String markup) {
        if (markup == null || markup.isBlank()) {
            throw new IllegalArgumentException("Content is empty");
        }

        String trimmed = markup.trim();
        if (!looksLikeHtml(trimmed)) {
            return trimmed;
        }

        Document html = org.jsoup.Jsoup.parse(trimmed);
        html.select("script, style, noscript, svg, iframe").remove();
        html.select("#side-nav, #nav-tree, #nav-sync, #MSearchSelectWindow, #MSearchResultsWindow").remove();
        return extractVisibleText(html);
    }

    static boolean looksLikeHtml(String value) {
        return value.startsWith("<") && value.contains(">");
    }

    private static Element selectBestContentRoot(Document html) {
        Elements candidates = html.select(CONTENT_ROOT_SELECTOR);
        Element best = null;
        int bestLength = 0;

        for (Element candidate : candidates) {
            int length = candidate.text().replaceAll("\\s+", " ").trim().length();
            if (length > bestLength) {
                bestLength = length;
                best = candidate;
            }
        }

        return best != null ? best : html.body();
    }

    private static int combinedLength(Set<String> parts) {
        return parts.stream().mapToInt(String::length).sum();
    }

    private void notifyRetry(String source, int failedAttempt, int maxRetries, String error) {
        HtmlFetchContext.listener().ifPresent(listener ->
                listener.onRetry(source, failedAttempt, maxRetries, error)
        );
    }

    private long backoffMs(int failedAttempt) {
        return 500L * failedAttempt;
    }

    private void sleepQuietly(long delayMs) {
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("HTML fetch interrupted", ex);
        }
    }

    private void appendVisibleText(Set<String> parts, Elements elements) {
        appendVisibleTextStatic(parts, elements);
    }

    private static void appendVisibleTextStatic(Set<String> parts, Elements elements) {
        for (Element element : elements) {
            String text = element.text().replaceAll("\\s+", " ").trim();
            if (!text.isBlank() && !isBoilerplateStatic(text)) {
                parts.add(text);
            }
        }
    }

    private boolean isBoilerplate(String text) {
        return isBoilerplateStatic(text);
    }

    private static boolean isBoilerplateStatic(String text) {
        return "Loading...".equals(text)
                || "Searching...".equals(text)
                || "No Matches".equals(text);
    }

    private boolean isSubstantial(List<org.springframework.ai.document.Document> documents) {
        return combinedLength(documents) >= 30;
    }

    private int combinedLength(List<org.springframework.ai.document.Document> documents) {
        return documents.stream()
                .map(org.springframework.ai.document.Document::getText)
                .map(String::trim)
                .filter(text -> !text.isBlank())
                .mapToInt(String::length)
                .sum();
    }
}
