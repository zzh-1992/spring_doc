package com.example.springdoc.service;

import com.example.springdoc.dto.TopicResponse;
import com.example.springdoc.entity.TopicEntity;
import com.example.springdoc.repository.DocumentRepository;
import com.example.springdoc.repository.TopicRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class TopicService {

    public static final String DEFAULT_SPRING_TOPIC = "Spring";
    public static final String DEFAULT_TRINO_TOPIC = "Trino";
    public static final String DEFAULT_RBAC_TOPIC = "RBAC";

    private final TopicRepository topicRepository;
    private final DocumentRepository documentRepository;

    public TopicService(TopicRepository topicRepository, DocumentRepository documentRepository) {
        this.topicRepository = topicRepository;
        this.documentRepository = documentRepository;
    }

    @Transactional(readOnly = true)
    public List<TopicResponse> listTopics() {
        return topicRepository.findAll().stream()
                .sorted((a, b) -> a.getName().compareToIgnoreCase(b.getName()))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TopicEntity getTopic(UUID topicId) {
        return topicRepository.findById(topicId)
                .orElseThrow(() -> new IllegalArgumentException("Topic not found: " + topicId));
    }

    @Transactional
    public TopicEntity createTopic(String name, String description) {
        if (topicRepository.existsByNameIgnoreCase(name)) {
            throw new IllegalArgumentException("Topic already exists: " + name);
        }

        TopicEntity topic = new TopicEntity();
        topic.setName(name.trim());
        topic.setDescription(description != null ? description.trim() : null);
        return topicRepository.save(topic);
    }

    @Transactional
    public TopicEntity ensureTopic(String name, String description) {
        return topicRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> createTopic(name, description));
    }

    @Transactional(readOnly = true)
    public TopicEntity resolveTopicId(UUID topicId) {
        if (topicId != null) {
            return getTopic(topicId);
        }
        return topicRepository.findByNameIgnoreCase(DEFAULT_SPRING_TOPIC)
                .orElseThrow(() -> new IllegalStateException("Default topic is not initialized"));
    }

    private TopicResponse toResponse(TopicEntity entity) {
        long count = documentRepository.countByTopicId(entity.getId());
        return TopicResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .documentCount(count)
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
