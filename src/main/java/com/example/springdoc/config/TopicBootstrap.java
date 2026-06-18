package com.example.springdoc.config;

import com.example.springdoc.entity.DocumentEntity;
import com.example.springdoc.entity.TopicEntity;
import com.example.springdoc.repository.DocumentRepository;
import com.example.springdoc.service.TopicService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TopicBootstrap implements ApplicationRunner {

    private final TopicService topicService;
    private final DocumentRepository documentRepository;

    public TopicBootstrap(TopicService topicService, DocumentRepository documentRepository) {
        this.topicService = topicService;
        this.documentRepository = documentRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        TopicEntity spring = topicService.ensureTopic(
                TopicService.DEFAULT_SPRING_TOPIC,
                "Spring Framework and Spring Boot documentation"
        );
        topicService.ensureTopic(
                TopicService.DEFAULT_TRINO_TOPIC,
                "Trino distributed SQL query engine documentation"
        );
        topicService.ensureTopic(
                TopicService.DEFAULT_RBAC_TOPIC,
                "RBAC personas, buckets, schemas, and onboarding documentation"
        );

        List<DocumentEntity> orphanDocuments = documentRepository.findByTopicIdIsNull();
        for (DocumentEntity document : orphanDocuments) {
            document.setTopicId(spring.getId());
            documentRepository.save(document);
        }
    }
}
