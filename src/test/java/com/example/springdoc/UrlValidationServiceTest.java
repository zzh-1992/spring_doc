package com.example.springdoc;

import com.example.springdoc.config.AppProperties;
import com.example.springdoc.service.UrlValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UrlValidationServiceTest {

    private UrlValidationService urlValidationService;

    @BeforeEach
    void setUp() {
        AppProperties properties = new AppProperties();
        urlValidationService = new UrlValidationService(properties);
    }

    @Test
    void acceptsPublicHttpsUrl() {
        var uri = urlValidationService.validateAndNormalize("https://docs.spring.io/spring-boot/index.html");
        assertEquals("docs.spring.io", uri.getHost());
    }

    @Test
    void sanitizesMalformedHrefBeforeValidation() {
        var uri = urlValidationService.validateAndNormalize(
                "https://spring.io/projects/spring-cloud-stream[Spring"
        );
        assertEquals("spring.io", uri.getHost());
        assertEquals("/projects/spring-cloud-stream", uri.getPath());
    }

    @Test
    void rejectsLocalhost() {
        assertThrows(IllegalArgumentException.class,
                () -> urlValidationService.validateAndNormalize("http://localhost:8080/doc"));
    }
}
