package com.example.springdoc.service;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.io.IOException;
import java.net.URI;

public final class WebPageFetcher {

    public static final String BROWSER_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

    private static final int TIMEOUT_MS = 20_000;

    private WebPageFetcher() {
    }

    public static Document fetch(String url) throws IOException {
        Connection.Response response = Jsoup.connect(url)
                .userAgent(BROWSER_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                .referrer(refererFor(url))
                .timeout(TIMEOUT_MS)
                .followRedirects(true)
                .ignoreContentType(true)
                .ignoreHttpErrors(true)
                .maxBodySize(0)
                .execute();

        validateResponse(response);
        return response.parse();
    }

    static void validateResponse(Connection.Response response) {
        int status = response.statusCode();
        if (status == 412 || status == 403 || status == 429) {
            throw new IllegalStateException(
                    "Site blocked the request (HTTP " + status
                            + "). This site may use anti-bot protection that requires a browser.");
        }

        if (status >= 400) {
            throw new IllegalStateException("Failed to read HTML resource (HTTP " + status + ")");
        }

        if (isWafChallengePage(response.body())) {
            throw new IllegalStateException(
                    "Site returned an anti-bot verification page. Pages that require JavaScript cannot be imported automatically.");
        }
    }

    static boolean isWafChallengePage(String html) {
        if (html == null || html.isBlank()) {
            return true;
        }

        String lower = html.toLowerCase();
        if (lower.contains("precondition failed")) {
            return true;
        }
        if (lower.contains("$_ts") && lower.contains("<script")) {
            return true;
        }
        if (lower.contains("acw_sc__v2") || lower.contains("goaway-waf")) {
            return true;
        }

        return false;
    }

    static String refererFor(String url) {
        if (url.startsWith("file:")) {
            return url;
        }

        try {
            URI uri = URI.create(url);
            if (uri.getScheme() == null || uri.getHost() == null) {
                return url;
            }
            return uri.getScheme() + "://" + uri.getHost() + "/";
        } catch (IllegalArgumentException ex) {
            return url;
        }
    }
}
