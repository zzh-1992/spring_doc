package com.example.springdoc.controller;

import com.example.springdoc.dto.CrawlJobStartResponse;
import com.example.springdoc.dto.CrawlJobStatusResponse;
import com.example.springdoc.dto.CrawlRequest;
import com.example.springdoc.dto.CrawlResponse;
import com.example.springdoc.dto.DtoMapper;
import com.example.springdoc.dto.DocumentResponse;
import com.example.springdoc.dto.ImportContentRequest;
import com.example.springdoc.dto.ImportUrlRequest;
import com.example.springdoc.dto.TopicClearResponse;
import com.example.springdoc.entity.DocumentEntity;
import com.example.springdoc.entity.TopicEntity;
import com.example.springdoc.repository.DocumentRepository;
import com.example.springdoc.service.CrawlJobService;
import com.example.springdoc.service.DocumentIngestionService;
import com.example.springdoc.service.SiteCrawlService;
import com.example.springdoc.service.TopicService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentRepository documentRepository;
    private final DocumentIngestionService documentIngestionService;
    private final SiteCrawlService siteCrawlService;
    private final CrawlJobService crawlJobService;
    private final TopicService topicService;

    public DocumentController(DocumentRepository documentRepository,
                              DocumentIngestionService documentIngestionService,
                              SiteCrawlService siteCrawlService,
                              CrawlJobService crawlJobService,
                              TopicService topicService) {
        this.documentRepository = documentRepository;
        this.documentIngestionService = documentIngestionService;
        this.siteCrawlService = siteCrawlService;
        this.crawlJobService = crawlJobService;
        this.topicService = topicService;
    }

    @GetMapping
    public List<DocumentResponse> listDocuments(@RequestParam(required = false) UUID topicId) {
        List<DocumentEntity> documents = topicId != null
                ? documentRepository.findByTopicIdOrderByCreatedAtDesc(topicId)
                : documentRepository.findAll();

        Map<UUID, String> topicNames = topicService.listTopics().stream()
                .collect(Collectors.toMap(
                        topic -> topic.getId(),
                        topic -> topic.getName()
                ));

        return documents.stream()
                .map(document -> DocumentResponse.builder()
                        .id(document.getId())
                        .topicId(document.getTopicId())
                        .topicName(document.getTopicId() != null
                                ? topicNames.get(document.getTopicId()) : null)
                        .title(document.getTitle())
                        .sourceType(document.getSourceType())
                        .sourceUrl(document.getSourceUrl())
                        .status(document.getStatus())
                        .chunkCount(document.getChunkCount())
                        .lastFetchedAt(document.getLastFetchedAt())
                        .createdAt(document.getCreatedAt())
                        .errorMessage(document.getErrorMessage())
                        .build())
                .toList();
    }

    @GetMapping("/{id}")
    public DocumentResponse getDocument(@PathVariable UUID id) {
        DocumentEntity entity = documentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Document not found: " + id));
        TopicEntity topic = entity.getTopicId() != null ? topicService.getTopic(entity.getTopicId()) : null;
        return DtoMapper.toDocumentResponse(entity, topic);
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse upload(@RequestPart("file") MultipartFile file,
                                   @RequestParam(required = false) UUID topicId) throws IOException {
        DocumentEntity entity = documentIngestionService.upload(file, topicId);
        TopicEntity topic = topicService.getTopic(entity.getTopicId());
        return DtoMapper.toDocumentResponse(entity, topic);
    }

    @PostMapping("/import-url")
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse importUrl(@Valid @RequestBody ImportUrlRequest request) {
        DocumentEntity entity = documentIngestionService.importFromUrl(
                request.getUrl(),
                request.getTitle(),
                request.getTopicId()
        );
        TopicEntity topic = topicService.getTopic(entity.getTopicId());
        return DtoMapper.toDocumentResponse(entity, topic);
    }

    @PostMapping("/import-content")
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse importContent(@Valid @RequestBody ImportContentRequest request) {
        DocumentEntity entity = documentIngestionService.importFromContent(
                request.getContent(),
                request.getTitle(),
                request.getSourceUrl(),
                request.getTopicId()
        );
        TopicEntity topic = topicService.getTopic(entity.getTopicId());
        return DtoMapper.toDocumentResponse(entity, topic);
    }

    @PostMapping("/crawl")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CrawlJobStartResponse startCrawl(@Valid @RequestBody CrawlRequest request) {
        return crawlJobService.startCrawl(request);
    }

    @GetMapping("/crawl/jobs/{jobId}")
    public CrawlJobStatusResponse getCrawlJob(@PathVariable UUID jobId) {
        return crawlJobService.getStatus(jobId);
    }

    @PostMapping("/crawl/sync")
    @ResponseStatus(HttpStatus.CREATED)
    public CrawlResponse crawlSync(@Valid @RequestBody CrawlRequest request) {
        return siteCrawlService.crawl(
                request.getSeedUrl(),
                request.getPathPrefix(),
                request.getMaxPages(),
                request.getTopicId(),
                request.getSkipExisting()
        );
    }

    @PostMapping("/{id}/refresh")
    public DocumentResponse refresh(@PathVariable UUID id) {
        DocumentEntity entity = documentIngestionService.refreshUrlDocument(id);
        TopicEntity topic = entity.getTopicId() != null ? topicService.getTopic(entity.getTopicId()) : null;
        return DtoMapper.toDocumentResponse(entity, topic);
    }

    @DeleteMapping("/by-topic/{topicId}")
    public TopicClearResponse clearTopicIndexes(@PathVariable UUID topicId) {
        TopicEntity topic = topicService.getTopic(topicId);
        int deletedCount = documentIngestionService.deleteAllByTopic(topicId);
        return TopicClearResponse.builder()
                .topicId(topic.getId())
                .topicName(topic.getName())
                .deletedCount(deletedCount)
                .build();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        documentIngestionService.delete(id);
    }
}
