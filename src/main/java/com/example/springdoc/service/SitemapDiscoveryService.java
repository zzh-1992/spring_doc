package com.example.springdoc.service;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class SitemapDiscoveryService {

    private static final Pattern SITEMAP_LINE = Pattern.compile("(?i)^Sitemap:\\s*(\\S+)");

    public List<String> discoverUrls(URI seed, String pathPrefix) {
        Set<String> urls = new LinkedHashSet<>();
        Queue<String> sitemapQueue = new ArrayDeque<>();

        for (String sitemapUrl : resolveSitemapCandidates(seed)) {
            sitemapQueue.add(sitemapUrl);
        }

        while (!sitemapQueue.isEmpty()) {
            String sitemapUrl = sitemapQueue.poll();
            try {
                Document xml = Jsoup.connect(sitemapUrl)
                        .userAgent(WebPageFetcher.BROWSER_USER_AGENT)
                        .header("Accept", "text/html,application/xml;q=0.9,*/*;q=0.8")
                        .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                        .timeout(15_000)
                        .get();

                Elements sitemapRefs = xml.select("sitemap > loc");
                if (!sitemapRefs.isEmpty()) {
                    for (Element ref : sitemapRefs) {
                        String nested = ref.text().trim();
                        if (!nested.isBlank()) {
                            sitemapQueue.add(nested);
                        }
                    }
                    continue;
                }

                for (Element loc : xml.select("url > loc")) {
                    String href = loc.text().trim();
                    if (href.isBlank()) {
                        continue;
                    }
                    CrawlUrlUtil.tryParseUri(href).ifPresent(candidate -> {
                        if (matchesDocScope(candidate, seed, pathPrefix)) {
                            urls.add(CrawlUrlUtil.canonicalize(candidate));
                        }
                    });
                }
            } catch (Exception ignored) {
                // Best effort: fall back to link crawling when sitemap is unavailable.
            }
        }

        return new ArrayList<>(urls);
    }

    private List<String> resolveSitemapCandidates(URI seed) {
        List<String> candidates = new ArrayList<>();
        candidates.add(seed.getScheme() + "://" + seed.getHost() + "/sitemap.xml");

        String path = seed.getPath();
        if (path != null && !path.isBlank()) {
            String prefix = path.endsWith("/") ? path : path.substring(0, path.lastIndexOf('/') + 1);
            candidates.add(seed.getScheme() + "://" + seed.getHost() + prefix + "sitemap.xml");
        }

        candidates.addAll(readRobotsSitemaps(seed));
        return candidates;
    }

    private List<String> readRobotsSitemaps(URI seed) {
        List<String> sitemaps = new ArrayList<>();
        try {
            String robotsUrl = seed.getScheme() + "://" + seed.getHost() + "/robots.txt";
            String body = Jsoup.connect(robotsUrl)
                    .userAgent(WebPageFetcher.BROWSER_USER_AGENT)
                    .timeout(10_000)
                    .ignoreContentType(true)
                    .execute()
                    .body();

            for (String line : body.split("\\R")) {
                Matcher matcher = SITEMAP_LINE.matcher(line.trim());
                if (matcher.find()) {
                    sitemaps.add(matcher.group(1).trim());
                }
            }
        } catch (Exception ignored) {
            // robots.txt is optional.
        }
        return sitemaps;
    }

    private boolean matchesDocScope(URI link, URI seed, String pathPrefix) {
        if (!seed.getHost().equalsIgnoreCase(link.getHost())) {
            return false;
        }

        String path = link.getPath();
        if (path == null || !path.startsWith(pathPrefix)) {
            return false;
        }

        String lowerPath = path.toLowerCase();
        if (lowerPath.endsWith(".png")
                || lowerPath.endsWith(".jpg")
                || lowerPath.endsWith(".svg")
                || lowerPath.endsWith(".css")
                || lowerPath.endsWith(".js")
                || lowerPath.endsWith(".ico")
                || lowerPath.endsWith(".woff")
                || lowerPath.endsWith(".woff2")
                || lowerPath.endsWith(".pdf")
                || lowerPath.endsWith(".zip")) {
            return false;
        }

        return lowerPath.endsWith(".html")
                || lowerPath.endsWith(".htm")
                || lowerPath.endsWith(".shtml")
                || lowerPath.endsWith("/")
                || !lowerPath.contains(".");
    }
}
