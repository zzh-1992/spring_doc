package com.example.springdoc.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class CrawlRequest {

    @NotBlank
    @Size(max = 2048)
    private String seedUrl;

    @Size(max = 512)
    private String pathPrefix;

    @Min(1)
    @Max(200000)
    private Integer maxPages;

    private UUID topicId;

    private Boolean skipExisting = true;
}
