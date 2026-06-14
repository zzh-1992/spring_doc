package com.example.springdoc.service;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CrawlUrlUtilTest {

    @Test
    void canonicalizeAddsIndexHtmlForTrailingSlash() {
        URI uri = URI.create("https://docs.spring.io/spring-boot/");
        assertEquals("https://docs.spring.io/spring-boot/index.html", CrawlUrlUtil.canonicalize(uri));
    }

    @Test
    void canonicalizeKeepsExplicitHtmlPath() {
        URI uri = URI.create("https://trino.io/docs/current/overview.html");
        assertEquals("https://trino.io/docs/current/overview.html", CrawlUrlUtil.canonicalize(uri));
    }

    @Test
    void stripFragmentRemovesHashSuffix() {
        assertEquals(
                "https://trino.io/docs/current/overview.html",
                CrawlUrlUtil.stripFragment("https://trino.io/docs/current/overview.html#section")
        );
    }

    @Test
    void urlVariantsIncludeCanonicalAndTrailingSlashForms() {
        List<String> variants = CrawlUrlUtil.urlVariants("https://docs.spring.io/spring-boot/");
        assertEquals(
                List.of(
                        "https://docs.spring.io/spring-boot/",
                        "https://docs.spring.io/spring-boot/index.html",
                        "https://docs.spring.io/spring-boot"
                ),
                variants
        );
    }

    @Test
    void tryParseUriStripsTrailingMarkdownLikeSuffix() {
        Optional<URI> uri = CrawlUrlUtil.tryParseUri(
                "https://spring.io/projects/spring-cloud-stream[Spring"
        );

        assertTrue(uri.isPresent());
        assertEquals("https://spring.io/projects/spring-cloud-stream", uri.get().toString());
    }

    @Test
    void sanitizeUrlRemovesIllegalCharactersAfterPath() {
        assertEquals(
                "https://docs.spring.io/spring-boot/index.html",
                CrawlUrlUtil.sanitizeUrl("https://docs.spring.io/spring-boot/index.html\" onclick")
        );
    }
}
