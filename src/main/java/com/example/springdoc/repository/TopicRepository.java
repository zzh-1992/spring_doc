package com.example.springdoc.repository;

import com.example.springdoc.entity.TopicEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TopicRepository extends JpaRepository<TopicEntity, UUID> {

    Optional<TopicEntity> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);
}
