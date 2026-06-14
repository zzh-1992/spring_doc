package com.example.springdoc.service;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentRetrievalRankerTest {

    @Test
    void prefersGuidePagesOverApiReferencePagesWhenSimilarityIsClose() {
        Document api = scoredDocument(
                "SpringBootMockMvcBuilderCustomizer MockMvcBuilderCustomizer",
                "https://docs.spring.io/spring-boot/api/java/index.html",
                0.81
        );
        Document guide = scoredDocument(
                "Spring Boot helps you to create stand-alone, production-grade applications.",
                "https://docs.spring.io/spring-boot/index.html",
                0.81
        );

        List<Document> ranked = DocumentRetrievalRanker.rank(List.of(api, guide), 1);

        assertEquals(1, ranked.size());
        assertTrue(ranked.get(0).getText().contains("production-grade"));
    }

    @Test
    void boostsChunksWithPrimaryGoalsLanguageWhenSimilarityIsClose() {
        Document generic = scoredDocument(
                "Configuration properties for datasource setup.",
                "https://docs.spring.io/spring-boot/reference/application-properties.html",
                0.80
        );
        Document goals = scoredDocument(
                "Our primary goals are to provide a faster getting-started experience.",
                "https://docs.spring.io/spring-boot/reference/io/index.html",
                0.80
        );

        List<Document> ranked = DocumentRetrievalRanker.rank(List.of(generic, goals), 1);

        assertEquals(1, ranked.size());
        assertTrue(ranked.get(0).getText().contains("primary goals"));
    }

    @Test
    void ranksHigherVectorScoreFirst() {
        Document low = scoredDocument("low", "https://docs.spring.io/spring-boot/index.html", 0.55);
        Document high = scoredDocument(
                "Our primary goals are to provide a faster getting-started experience.",
                "https://docs.spring.io/spring-boot/documentation.html",
                0.92
        );
        assertEquals(0.92, high.getScore());
        assertEquals(0.55, low.getScore());

        List<Document> ranked = DocumentRetrievalRanker.rank(List.of(low, high), 1);

        assertEquals(1, ranked.size());
        assertEquals(
                "Our primary goals are to provide a faster getting-started experience.",
                ranked.get(0).getText()
        );
    }

    @Test
    void keepsHighSimilarityGoalsChunkAheadOfManyIndexChunks() {
        List<Document> candidates = new ArrayList<>();
        for (int index = 0; index < 6; index++) {
            candidates.add(scoredDocument(
                    "Spring Boot index navigation chunk " + index,
                    "https://docs.spring.io/spring-boot/index.html",
                    0.60 - (index * 0.01)
            ));
        }
        candidates.add(1, scoredDocument(
                "Our primary goals are to provide a faster getting-started experience.",
                "https://docs.spring.io/spring-boot/documentation.html",
                0.92
        ));

        assertEquals(7, candidates.size());
        assertEquals(0.92, candidates.get(1).getScore());

        List<Document> ranked = DocumentRetrievalRanker.rank(candidates, 3);

        assertEquals(3, ranked.size());
        assertTrue(ranked.get(0).getText().contains("primary goals"));
        assertTrue(ranked.stream().anyMatch(doc -> doc.getMetadata().get("source").toString().contains("index.html")));
    }

    private static Document scoredDocument(String text, String source, double score) {
        return Document.builder()
                .text(text)
                .metadata(Map.of("source", source))
                .score(score)
                .build();
    }
}
