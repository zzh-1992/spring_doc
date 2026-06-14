package com.example.springdoc.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class ImportContentRequest {

    @NotBlank
    @Size(max = 2_000_000)
    private String content;

    @Size(max = 255)
    private String title;

    @Size(max = 2048)
    private String sourceUrl;

    private UUID topicId;
}
