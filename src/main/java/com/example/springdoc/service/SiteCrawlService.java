package com.example.springdoc.service;

import com.example.springdoc.config.AppProperties;
import com.example.springdoc.dto.CrawlResponse;
import com.example.springdoc.dto.DtoMapper;
import com.example.springdoc.dto.DocumentResponse;
import com.example.springdoc.entity.DocumentEntity;
import com.example.springdoc.model.DocumentStatus;
import com.example.springdoc.repository.DocumentRepository;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class SiteCrawlService {

    private final DocumentIngestionService documentIngestionService;
    private final UrlValidationService urlValidationService;
    private final SitemapDiscoveryService sitemapDiscoveryService;
    private final DocumentRepository documentRepository;
    private final TopicService topicService;
    private final AppProperties appProperties;
    private final ThreadPoolTaskExecutor crawlWorkerExecutor;

    public SiteCrawlService(DocumentIngestionService documentIngestionService,
                            UrlValidationService urlValidationService,
                            SitemapDiscoveryService sitemapDiscoveryService,
                            DocumentRepository documentRepository,
                            TopicService topicService,
                            AppProperties appProperties,
                            @Qualifier("crawlWorkerExecutor") ThreadPoolTaskExecutor crawlWorkerExecutor) {
        this.documentIngestionService = documentIngestionService;
        this.urlValidationService = urlValidationService;
        this.sitemapDiscoveryService = sitemapDiscoveryService;
        this.documentRepository = documentRepository;
        this.topicService = topicService;
        this.appProperties = appProperties;
        this.crawlWorkerExecutor = crawlWorkerExecutor;
    }

    public CrawlResponse crawl(String seedUrl,
                               String pathPrefix,
                               Integer maxPages,
                               UUID topicId,
                               Boolean skipExisting) {
        return crawl(seedUrl, pathPrefix, maxPages, topicId, skipExisting, null);
    }

    public CrawlResponse crawl(String seedUrl,
                               String pathPrefix,
                               Integer maxPages,
                               UUID topicId,
                               Boolean skipExisting,
                               CrawlProgress progress) {
        URI seed = urlValidationService.validateAndNormalize(seedUrl);
        UUID resolvedTopicId = topicService.resolveTopicId(topicId).getId();
        String effectivePrefix = pathPrefix != null && !pathPrefix.isBlank()
                ? normalizePrefix(pathPrefix)
                : derivePathPrefix(seed);
        int pageLimit = maxPages != null ? maxPages : appProperties.getCrawl().getMaxPages();
        boolean shouldSkipExisting = skipExisting == null || skipExisting;
        int parallelism = Math.max(1, appProperties.getCrawl().getParallelism());

        CrawlState state = new CrawlState(
                seed,
                resolvedTopicId,
                effectivePrefix,
                pageLimit,
                shouldSkipExisting,
                progress,
                CrawlUrlUtil.canonicalize(seed)
        );

        if (progress != null) {
            progress.beginSitemapDiscovery();
        }
        for (String sitemapUrl : sitemapDiscoveryService.discoverUrls(seed, effectivePrefix)) {
            state.enqueue(sitemapUrl);
        }
        state.updateDiscovered();

        runParallelCrawl(state, parallelism);

        return CrawlResponse.builder()
                .seedUrl(state.normalizedSeed)
                .pathPrefix(effectivePrefix)
                .discoveredCount(state.discovered.size())
                .importedCount(state.importedCount.get())
                .skippedCount(state.skippedCount.get())
                .failedCount(state.failures.size())
                .imported(new ArrayList<>(state.imported))
                .failures(new ArrayList<>(state.failures))
                .build();
    }

    private void runParallelCrawl(CrawlState state, int parallelism) {
        CountDownLatch latch = new CountDownLatch(parallelism);
        for (int i = 0; i < parallelism; i++) {
            crawlWorkerExecutor.execute(() -> {
                try {
                    workerLoop(state);
                } finally {
                    latch.countDown();
                }
            });
        }

        try {
            latch.await();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Crawl interrupted", ex);
        }
    }

    private void workerLoop(CrawlState state) {
        while (true) {
            if (state.importedCount.get() >= state.pageLimit) {
                return;
            }

            String currentUrl = state.pending.poll();
            if (currentUrl == null) {
                if (state.inFlight.get() == 0 && state.pending.isEmpty()) {
                    return;
                }
                sleepQuietly(50);
                continue;
            }

            state.inFlight.incrementAndGet();
            try {
                processPage(currentUrl, state);
            } finally {
                state.inFlight.decrementAndGet();
            }
        }
    }

    private void processPage(String currentUrl, CrawlState state) {
        if (state.shouldSkipExisting && isAlreadyIndexed(state.topicId, currentUrl)) {
            state.skippedCount.incrementAndGet();
            if (state.progress != null) {
                state.progress.beginSkip(currentUrl);
                state.progress.recordSkipped(currentUrl);
                state.updateDiscovered();
            }
            discoverLinks(currentUrl, state);
            return;
        }

        if (!state.reserveImportSlot()) {
            return;
        }

        if (state.progress != null) {
            state.progress.beginImport(currentUrl);
        }

        try {
            HtmlFetchContext.runWith(
                    (url, retryAttempt, maxRetries, error) -> {
                        if (state.progress != null) {
                            state.progress.recordRetry(url, retryAttempt, maxRetries, error);
                        }
                    },
                    () -> {
                        DocumentEntity entity = documentIngestionService.importFromUrl(
                                currentUrl,
                                null,
                                state.topicId
                        );
                        state.imported.add(DtoMapper.toDocumentResponse(entity));
                        if (state.progress != null) {
                            state.progress.recordImported(currentUrl, entity.getTitle());
                            state.updateDiscovered();
                        }
                    }
            );
        } catch (RuntimeException ex) {
            state.releaseImportSlot();
            state.failures.add(CrawlResponse.CrawlFailure.builder()
                    .url(currentUrl)
                    .error(ex.getMessage())
                    .build());
            if (state.progress != null) {
                state.progress.recordFailed(currentUrl, ex.getMessage());
                state.updateDiscovered();
            }
        }

        discoverLinks(currentUrl, state);
        sleepBetweenRequests();
    }

    private boolean isAlreadyIndexed(UUID topicId, String url) {
        return documentRepository.findByTopicIdAndSourceUrlIn(topicId, CrawlUrlUtil.urlVariants(url)).stream()
                .anyMatch(doc -> doc.getStatus() == DocumentStatus.INDEXED);
    }

    private void discoverLinks(String pageUrl, CrawlState state) {
        try {
            Document html = Jsoup.connect(pageUrl)
                    .userAgent(WebPageFetcher.BROWSER_USER_AGENT)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                    .referrer(WebPageFetcher.refererFor(pageUrl))
                    .timeout(15_000)
                    .get();

            Elements links = html.select("a[href]");
            for (Element link : links) {
                String href = link.attr("abs:href");
                if (href.isBlank()) {
                    continue;
                }

                CrawlUrlUtil.tryParseUri(href).ifPresent(candidate -> {
                    if (!isDocPage(candidate, state.seed, state.pathPrefix)) {
                        return;
                    }
                    state.enqueue(CrawlUrlUtil.canonicalize(candidate));
                });
            }
            state.updateDiscovered();
        } catch (Exception ex) {
            // Link discovery failure should not fail an already-imported page.
        }
    }

    private boolean isDocPage(URI link, URI seed, String pathPrefix) {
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

    private String derivePathPrefix(URI seed) {
        String path = seed.getPath();
        if (path == null || path.isBlank()) {
            return "/";
        }

        int secondSlash = path.indexOf('/', 1);
        if (secondSlash > 0) {
            return path.substring(0, secondSlash + 1);
        }

        return path.endsWith("/") ? path : path + "/";
    }

    private String normalizePrefix(String pathPrefix) {
        return pathPrefix.startsWith("/") ? pathPrefix : "/" + pathPrefix;
    }

    private void sleepBetweenRequests() {
        int delayMs = appProperties.getCrawl().getDelayMs();
        if (delayMs <= 0) {
            return;
        }
        sleepQuietly(delayMs);
    }

    private void sleepQuietly(long delayMs) {
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private static final class CrawlState {
        private final URI seed;
        private final UUID topicId;
        private final String pathPrefix;
        private final int pageLimit;
        private final boolean shouldSkipExisting;
        private final CrawlProgress progress;
        private final String normalizedSeed;
        private final Set<String> discovered = ConcurrentHashMap.newKeySet();
        private final ConcurrentLinkedQueue<String> pending = new ConcurrentLinkedQueue<>();
        private final CopyOnWriteArrayList<DocumentResponse> imported = new CopyOnWriteArrayList<>();
        private final CopyOnWriteArrayList<CrawlResponse.CrawlFailure> failures = new CopyOnWriteArrayList<>();
        private final AtomicInteger skippedCount = new AtomicInteger();
        private final AtomicInteger inFlight = new AtomicInteger();
        private final AtomicInteger importedCount = new AtomicInteger();

        private CrawlState(URI seed,
                           UUID topicId,
                           String pathPrefix,
                           int pageLimit,
                           boolean shouldSkipExisting,
                           CrawlProgress progress,
                           String normalizedSeed) {
            this.seed = seed;
            this.topicId = topicId;
            this.pathPrefix = pathPrefix;
            this.pageLimit = pageLimit;
            this.shouldSkipExisting = shouldSkipExisting;
            this.progress = progress;
            this.normalizedSeed = normalizedSeed;
            enqueue(normalizedSeed);
        }

        private void enqueue(String canonicalUrl) {
            if (discovered.add(canonicalUrl)) {
                pending.add(canonicalUrl);
            }
        }

        private void updateDiscovered() {
            if (progress != null) {
                progress.updateDiscoveredCount(discovered.size());
            }
        }

        private synchronized boolean reserveImportSlot() {
            if (importedCount.get() >= pageLimit) {
                return false;
            }
            importedCount.incrementAndGet();
            return true;
        }

        private synchronized void releaseImportSlot() {
            if (importedCount.get() > 0) {
                importedCount.decrementAndGet();
            }
        }
    }
}
