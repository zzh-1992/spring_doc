package com.example.springdoc.service;

import com.example.springdoc.config.AppProperties;
import com.example.springdoc.entity.DocumentEntity;
import com.example.springdoc.model.DocumentSourceType;
import com.example.springdoc.model.DocumentStatus;
import com.example.springdoc.entity.TopicEntity;
import com.example.springdoc.repository.DocumentRepository;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class DocumentIngestionService {

    private static final String METADATA_DOCUMENT_ID = "document_id";
    private static final String METADATA_TOPIC_ID = "topic_id";
    private static final String METADATA_SOURCE_TYPE = "source_type";
    private static final String METADATA_SOURCE = "source";

    private final DocumentRepository documentRepository;
    private final VectorStore vectorStore;
    private final AppProperties appProperties;
    private final UrlValidationService urlValidationService;
    private final ContentHashUtil contentHashUtil;
    private final WebPageTitleService webPageTitleService;
    private final TopicService topicService;
    private final WebContentExtractor webContentExtractor;

    public DocumentIngestionService(DocumentRepository documentRepository,
                                    VectorStore vectorStore,
                                    AppProperties appProperties,
                                    UrlValidationService urlValidationService,
                                    ContentHashUtil contentHashUtil,
                                    WebPageTitleService webPageTitleService,
                                    TopicService topicService,
                                    WebContentExtractor webContentExtractor) {
        this.documentRepository = documentRepository;
        this.vectorStore = vectorStore;
        this.appProperties = appProperties;
        this.urlValidationService = urlValidationService;
        this.contentHashUtil = contentHashUtil;
        this.webPageTitleService = webPageTitleService;
        this.topicService = topicService;
        this.webContentExtractor = webContentExtractor;
    }

    @Transactional
    public DocumentEntity importFromUrl(String rawUrl, String title, UUID topicId) {
        URI uri = urlValidationService.validateAndNormalize(rawUrl);
        UUID resolvedTopicId = topicService.resolveTopicId(topicId).getId();
        String canonicalUrl = CrawlUrlUtil.canonicalize(uri);

        List<DocumentEntity> existing = documentRepository.findByTopicIdAndSourceUrlIn(
                resolvedTopicId,
                CrawlUrlUtil.urlVariants(canonicalUrl)
        );
        if (!existing.isEmpty()) {
            DocumentEntity primary = selectPrimaryDocument(existing);
            removeDuplicateDocuments(existing, primary);
            return reindexUrlDocument(primary, uri, title);
        }

        DocumentEntity entity = new DocumentEntity();
        entity.setTitle(webPageTitleService.resolveTitle(uri, title));
        entity.setTopicId(resolvedTopicId);
        entity.setSourceType(DocumentSourceType.URL);
        entity.setSourceUrl(canonicalUrl);
        entity.setStatus(DocumentStatus.INDEXING);
        entity.setLastFetchedAt(Instant.now());
        entity = documentRepository.save(entity);

        try {
            indexUrl(entity, uri);
            entity.setStatus(DocumentStatus.INDEXED);
        } catch (RuntimeException ex) {
            entity.setStatus(DocumentStatus.FAILED);
            entity.setErrorMessage(ex.getMessage());
            throw ex;
        } finally {
            documentRepository.save(entity);
        }

        return entity;
    }

    @Transactional
    public DocumentEntity importFromContent(String rawContent, String title, String sourceUrl, UUID topicId) {
        UUID resolvedTopicId = topicService.resolveTopicId(topicId).getId();
        String extracted = webContentExtractor.extractFromMarkup(rawContent);
        if (extracted.length() < 30) {
            throw new IllegalArgumentException("Content is too short to index after extraction");
        }

        String resolvedSourceUrl = resolveOptionalSourceUrl(sourceUrl);

        DocumentEntity entity = new DocumentEntity();
        entity.setTitle(resolvePasteTitle(title, rawContent, extracted));
        entity.setTopicId(resolvedTopicId);
        entity.setSourceType(DocumentSourceType.PASTE);
        entity.setSourceUrl(resolvedSourceUrl);
        entity.setStatus(DocumentStatus.INDEXING);
        entity.setLastFetchedAt(Instant.now());
        entity = documentRepository.save(entity);

        try {
            indexText(entity, extracted, resolvedSourceUrl);
            entity.setStatus(DocumentStatus.INDEXED);
        } catch (RuntimeException ex) {
            entity.setStatus(DocumentStatus.FAILED);
            entity.setErrorMessage(ex.getMessage());
            throw ex;
        } finally {
            documentRepository.save(entity);
        }

        return entity;
    }

    @Transactional
    public DocumentEntity upload(MultipartFile file, UUID topicId) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty");
        }

        UUID resolvedTopicId = topicService.resolveTopicId(topicId).getId();

        Path uploadDir = Path.of(appProperties.getDocument().getUploadDir());
        Files.createDirectories(uploadDir);

        String originalName = Path.of(file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload.bin")
                .getFileName()
                .toString();
        Path target = uploadDir.resolve(UUID.randomUUID() + "_" + originalName);
        file.transferTo(target);

        DocumentEntity entity = new DocumentEntity();
        entity.setTitle(originalName);
        entity.setTopicId(resolvedTopicId);
        entity.setSourceType(DocumentSourceType.UPLOAD);
        entity.setFilePath(target.toString());
        entity.setStatus(DocumentStatus.INDEXING);
        entity = documentRepository.save(entity);

        try {
            indexFile(entity, new FileSystemResource(target));
            entity.setStatus(DocumentStatus.INDEXED);
        } catch (RuntimeException ex) {
            entity.setStatus(DocumentStatus.FAILED);
            entity.setErrorMessage(ex.getMessage());
            throw ex;
        } finally {
            documentRepository.save(entity);
        }

        return entity;
    }

    @Transactional
    public void delete(UUID documentId) {
        DocumentEntity entity = documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalArgumentException("Document not found: " + documentId));

        deleteEntity(entity);
    }

    @Transactional
    public int deleteAllByTopic(UUID topicId) {
        TopicEntity topic = topicService.getTopic(topicId);
        List<DocumentEntity> documents = documentRepository.findByTopicIdOrderByCreatedAtDesc(topic.getId());
        if (documents.isEmpty()) {
            return 0;
        }

        vectorStore.delete(VectorFilterUtil.build(topic.getId(), null));

        for (DocumentEntity entity : documents) {
            cleanupUploadedFile(entity);
        }
        documentRepository.deleteAllInBatch(documents);
        return documents.size();
    }

    private void deleteEntity(DocumentEntity entity) {
        vectorStore.delete(documentFilter(entity.getId()));
        documentRepository.delete(entity);
        cleanupUploadedFile(entity);
    }

    private void cleanupUploadedFile(DocumentEntity entity) {
        if (entity.getFilePath() != null) {
            try {
                Files.deleteIfExists(Path.of(entity.getFilePath()));
            } catch (IOException ignored) {
                // Best effort cleanup for uploaded files.
            }
        }
    }

    @Transactional
    public DocumentEntity refreshUrlDocument(UUID documentId) {
        DocumentEntity entity = documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalArgumentException("Document not found: " + documentId));

        if (entity.getSourceType() != DocumentSourceType.URL || entity.getSourceUrl() == null) {
            throw new IllegalArgumentException("Only URL documents can be refreshed");
        }

        return reindexUrlDocument(entity, CrawlUrlUtil.tryParseUri(entity.getSourceUrl())
                .orElseThrow(() -> new IllegalArgumentException("Invalid stored document URL")), null);
    }

    private DocumentEntity reindexUrlDocument(DocumentEntity entity, URI uri, String title) {
        vectorStore.delete(documentFilter(entity.getId()));

        entity.setSourceUrl(CrawlUrlUtil.canonicalize(uri));
        entity.setTitle(webPageTitleService.resolveTitle(uri, title));
        entity.setStatus(DocumentStatus.INDEXING);
        entity.setErrorMessage(null);
        entity.setLastFetchedAt(Instant.now());
        documentRepository.save(entity);

        try {
            indexUrl(entity, uri);
            entity.setStatus(DocumentStatus.INDEXED);
        } catch (RuntimeException ex) {
            entity.setStatus(DocumentStatus.FAILED);
            entity.setErrorMessage(ex.getMessage());
            throw ex;
        } finally {
            documentRepository.save(entity);
        }

        return entity;
    }

    private DocumentEntity selectPrimaryDocument(List<DocumentEntity> documents) {
        return documents.stream()
                .sorted(Comparator
                        .comparing((DocumentEntity doc) -> doc.getStatus() == DocumentStatus.INDEXED).reversed()
                        .thenComparing(DocumentEntity::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(DocumentEntity::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .findFirst()
                .orElseThrow();
    }

    private void removeDuplicateDocuments(List<DocumentEntity> documents, DocumentEntity primary) {
        for (DocumentEntity duplicate : documents) {
            if (!duplicate.getId().equals(primary.getId())) {
                delete(duplicate.getId());
            }
        }
    }

    private void indexUrl(DocumentEntity entity, URI uri) {
        List<Document> documents = webContentExtractor.extract(uri);
        indexDocuments(entity, documents);
    }

    private void indexText(DocumentEntity entity, String text, String sourceUrl) {
        Map<String, Object> metadata = new HashMap<>();
        if (sourceUrl != null && !sourceUrl.isBlank()) {
            metadata.put("source", sourceUrl);
        }
        indexDocuments(entity, List.of(new Document(text, metadata)));
    }

    private String resolveOptionalSourceUrl(String sourceUrl) {
        if (sourceUrl == null || sourceUrl.isBlank()) {
            return null;
        }
        return CrawlUrlUtil.tryParseUri(sourceUrl.trim())
                .map(CrawlUrlUtil::canonicalize)
                .orElse(sourceUrl.trim());
    }

    private String resolvePasteTitle(String requestedTitle, String rawContent, String extracted) {
        if (requestedTitle != null && !requestedTitle.isBlank()) {
            return requestedTitle.trim();
        }

        if (WebContentExtractor.looksLikeHtml(rawContent)) {
            org.jsoup.nodes.Document html = org.jsoup.Jsoup.parse(rawContent);
            String pageTitle = html.title().trim();
            if (!pageTitle.isBlank()) {
                return pageTitle;
            }
        }

        return extracted.lines()
                .map(String::trim)
                .filter(line -> !line.isBlank())
                .findFirst()
                .orElse("Pasted document");
    }

    private void indexFile(DocumentEntity entity, Resource resource) {
        TikaDocumentReader reader = new TikaDocumentReader(resource);
        indexDocuments(entity, reader.get());
    }

    private void indexDocuments(DocumentEntity entity, List<Document> documents) {
        if (documents.isEmpty()) {
            throw new IllegalArgumentException("No content extracted from document source");
        }

        String combined = documents.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n"));

        entity.setContentHash(contentHashUtil.sha256(combined));

        List<Document> enriched = documents.stream()
                .map(doc -> enrichDocument(doc, entity))
                .toList();

        TokenTextSplitter splitter = new TokenTextSplitter(
                appProperties.getDocument().getChunkSize(),
                appProperties.getDocument().getChunkOverlap(),
                5,
                10000,
                true
        );

        List<Document> chunks = splitter.apply(enriched);
        if (chunks.isEmpty()) {
            if (combined.length() >= 30) {
                chunks = enriched;
            } else {
                throw new IllegalArgumentException(
                        "Document content is too short to index. "
                                + "This page may be a navigation shell with little static text. "
                                + "Try a content page or use whole-site crawl from a file listing page."
                );
            }
        }

        addInBatches(chunks);
        entity.setChunkCount(chunks.size());
    }

    private void addInBatches(List<Document> chunks) {
        int batchSize = 10;
        for (int i = 0; i < chunks.size(); i += batchSize) {
            int end = Math.min(i + batchSize, chunks.size());
            vectorStore.add(chunks.subList(i, end));
        }
    }

    private Document enrichDocument(Document document, DocumentEntity entity) {
        Map<String, Object> metadata = new HashMap<>(document.getMetadata());
        metadata.put(METADATA_DOCUMENT_ID, entity.getId().toString());
        metadata.put(METADATA_TOPIC_ID, entity.getTopicId().toString());
        metadata.put(METADATA_SOURCE_TYPE, entity.getSourceType().name());
        metadata.put(METADATA_SOURCE, entity.getSourceUrl() != null ? entity.getSourceUrl() : entity.getTitle());
        return new Document(document.getText(), metadata);
    }

    private Filter.Expression documentFilter(UUID documentId) {
        return new FilterExpressionBuilder()
                .eq(METADATA_DOCUMENT_ID, documentId.toString())
                .build();
    }
}
