package com.example.springdoc.service;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebContentExtractorTest {

    private final WebContentExtractor extractor = new WebContentExtractor();

    @Test
    void extractsDoxygenIndexPage() {
        List<org.springframework.ai.document.Document> documents = extractor.extract(
                URI.create("https://doxygen.postgresql.org/index.html")
        );

        String combined = String.join("\n", documents.stream()
                .map(org.springframework.ai.document.Document::getText)
                .toList());

        assertFalse(documents.isEmpty(), "expected extracted documents");
        assertTrue(combined.length() >= 30, "expected meaningful text from doxygen index page");
        assertTrue(combined.contains("PostgreSQL"), combined);
    }

    @Test
    void extractsFromPastedHtmlMarkup() {
        String html = """
                <html><head><title>国家卫生健康委通知</title></head>
                <body><div class="TRS_Editor"><p>关于加强公共卫生体系建设的通知，要求各地结合实际抓好落实，完善应急机制。</p></div></body></html>
                """;
        String text = extractor.extractFromMarkup(html);

        assertTrue(text.contains("国家卫生健康委通知"));
        assertTrue(text.contains("公共卫生体系建设"));
    }
}
