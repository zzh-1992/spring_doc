package com.example.springdoc.service;

import com.example.springdoc.config.AppProperties;
import com.example.springdoc.dto.AskResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class RagService {

    private static final int RETRIEVAL_CANDIDATE_MULTIPLIER = 4;

    private static final String SYSTEM_PROMPT = """
            You are a documentation assistant. Answer using only the context excerpts provided in the user message.
            Reply in the same language as the user's question.
            When the excerpts contain relevant information, answer clearly and concisely using that material.
            When the excerpts do not contain enough information, explain that the indexed documents do not cover \
            this point — never reply with vague refusals such as "You don't know."
            Do not invent facts beyond the excerpts.
            """;

    private final ChatClient chatClient;
    private final VectorStore vectorStore;
    private final AppProperties appProperties;

    public RagService(ChatClient chatClient, VectorStore vectorStore, AppProperties appProperties) {
        this.chatClient = chatClient;
        this.vectorStore = vectorStore;
        this.appProperties = appProperties;
    }

    public AskResponse ask(String question, UUID topicId, UUID documentId) {
        List<Document> retrieved = retrieveDocuments(question, topicId, documentId);
        List<AskResponse.Citation> citations = buildCitations(retrieved);

        String answer = chatClient.prompt()
                .system(SYSTEM_PROMPT)
                .user(buildUserMessage(question, retrieved))
                .call()
                .content();

        return AskResponse.builder()
                .answer(answer)
                .citations(citations)
                .mode(com.example.springdoc.model.AnswerMode.RAG)
                .toolCalls(List.of())
                .structured(null)
                .build();
    }

    public List<Document> retrieveDocuments(String question, UUID topicId, UUID documentId) {
        return retrieve(question, topicId, documentId);
    }

    public List<AskResponse.Citation> buildCitations(List<Document> documents) {
        return documents.stream()
                .map(this::toCitation)
                .toList();
    }

    public String formatContext(List<Document> documents) {
        return formatContextInternal(documents);
    }

    private List<Document> retrieve(String question, UUID topicId, UUID documentId) {
        int topK = appProperties.getRag().getTopK();
        int candidateCount = Math.max(topK, topK * RETRIEVAL_CANDIDATE_MULTIPLIER);

        SearchRequest.Builder builder = SearchRequest.builder()
                .query(question)
                .topK(candidateCount);

        Filter.Expression filter = VectorFilterUtil.build(topicId, documentId);
        if (filter != null) {
            builder.filterExpression(filter);
        }

        List<Document> candidates = vectorStore.similaritySearch(builder.build());
        return DocumentRetrievalRanker.rank(candidates, topK);
    }

    private String buildUserMessage(String question, List<Document> retrieved) {
        return """
                Context excerpts:
                %s

                Question: %s
                """.formatted(formatContextInternal(retrieved), question);
    }

    private String formatContextInternal(List<Document> documents) {
        if (documents.isEmpty()) {
            return "(No matching excerpts were retrieved from the indexed documents.)";
        }

        return documents.stream()
                .map(this::formatDocument)
                .collect(Collectors.joining("\n\n"));
    }

    private String formatDocument(Document document) {
        Object source = document.getMetadata().get("source");
        StringBuilder chunk = new StringBuilder();
        if (source != null) {
            chunk.append("Source: ").append(source).append('\n');
        }
        chunk.append(document.getText());
        return chunk.toString();
    }

    private AskResponse.Citation toCitation(Document document) {
        Object source = document.getMetadata().get("source");
        String excerpt = document.getText();
        if (excerpt.length() > 240) {
            excerpt = excerpt.substring(0, 240) + "...";
        }
        return AskResponse.Citation.builder()
                .source(source != null ? source.toString() : "unknown")
                .excerpt(excerpt)
                .build();
    }
}
