package com.example.springdoc.service;

import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WebPageTitleServiceTest {

    private final WebPageTitleService service = new WebPageTitleService();

    @Test
    void cleansSpringDocsTitle() {
        assertEquals("Overview · Spring Boot", service.cleanPageTitle("Overview :: Spring Boot"));
    }

    @Test
    void collapsesDuplicateSiteTitle() {
        assertEquals("Spring Boot", service.cleanPageTitle("Spring Boot :: Spring Boot"));
    }

    @Test
    void derivesTitleFromParentPathForIndexHtml() {
        URI uri = URI.create("https://docs.spring.io/spring-boot/reference/features/index.html");
        assertEquals("features", service.deriveTitleFromUrl(uri));
    }

    @Test
    void derivesTitleFromFileName() {
        URI uri = URI.create("https://docs.spring.io/spring-boot/reference/using/build-systems.html");
        assertEquals("build systems", service.deriveTitleFromUrl(uri));
    }

    @Test
    void prefersUserProvidedTitle() {
        URI uri = URI.create("https://docs.spring.io/spring-boot/index.html");
        assertEquals("My Custom Title", service.resolveTitle(uri, "My Custom Title"));
    }
}
