package com.example.springdoc.service;

import org.springframework.ai.document.Document;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

final class DocumentRetrievalRanker {

    private DocumentRetrievalRanker() {
    }

    static List<Document> rank(List<Document> candidates, int topK) {
        if (candidates.isEmpty() || topK <= 0) {
            return List.of();
        }

        List<RankedDocument> ranked = new ArrayList<>(candidates.size());
        for (int index = 0; index < candidates.size(); index++) {
            Document document = candidates.get(index);
            ranked.add(new RankedDocument(
                    document,
                    index,
                    resolveVectorScore(document, index, candidates.size()),
                    heuristicScore(document)
            ));
        }

        ranked.sort(Comparator
                .comparingDouble((RankedDocument rankedDocument) -> rankedDocument.vectorScore())
                .reversed()
                .thenComparing(Comparator.comparingInt(RankedDocument::heuristicScore).reversed())
                .thenComparingInt(RankedDocument::originalIndex));

        return ranked.stream()
                .limit(topK)
                .map(RankedDocument::document)
                .toList();
    }

    private static double resolveVectorScore(Document document, int originalIndex, int candidateCount) {
        Double score = document.getScore();
        if (score != null) {
            return score;
        }
        // Preserve vector-store ordering when similarity score is unavailable (e.g. unit tests).
        return candidateCount <= 1 ? 1.0d : (candidateCount - originalIndex) / (double) candidateCount;
    }

    private static int heuristicScore(Document document) {
        String source = metadataSource(document);
        String text = document.getText() != null ? document.getText().toLowerCase(Locale.ROOT) : "";
        int score = 0;

        if (isGuideSource(source)) {
            score += 12;
        } else if (isApiReferenceSource(source)) {
            score -= 8;
        }

        if (containsAny(text,
                "primary goals",
                "core goal",
                "production-grade",
                "stand-alone",
                "standalone",
                "helps you",
                "getting started")) {
            score += 6;
        }

        return score;
    }

    private static boolean isGuideSource(String source) {
        if (source.isBlank()) {
            return false;
        }
        String lower = source.toLowerCase(Locale.ROOT);
        return lower.endsWith("/index.html")
                || lower.contains("/documentation.html")
                || lower.contains("getting-started")
                || lower.contains("/overview")
                || lower.contains("/introduction");
    }

    private static boolean isApiReferenceSource(String source) {
        return source.toLowerCase(Locale.ROOT).contains("/api/java/");
    }

    private static boolean containsAny(String text, String... phrases) {
        for (String phrase : phrases) {
            if (text.contains(phrase)) {
                return true;
            }
        }
        return false;
    }

    private static String metadataSource(Document document) {
        Object source = document.getMetadata().get("source");
        return source != null ? source.toString() : "";
    }

    private record RankedDocument(Document document, int originalIndex, double vectorScore, int heuristicScore) {
    }
}
