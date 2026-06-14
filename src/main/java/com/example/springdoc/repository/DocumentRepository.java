package com.example.springdoc.repository;

import com.example.springdoc.entity.DocumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.springdoc.model.DocumentSourceType;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface DocumentRepository extends JpaRepository<DocumentEntity, UUID> {

    List<DocumentEntity> findByTopicIdOrderByCreatedAtDesc(UUID topicId);

    List<DocumentEntity> findByTopicIdIsNull();

    long countByTopicId(UUID topicId);

    List<DocumentEntity> findByTopicIdAndSourceUrlIn(UUID topicId, Collection<String> sourceUrls);

    List<DocumentEntity> findByTopicIdAndSourceType(UUID topicId, DocumentSourceType sourceType);
}
