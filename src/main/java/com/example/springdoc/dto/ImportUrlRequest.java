package com.example.springdoc.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class ImportUrlRequest {

    @NotBlank
    @Size(max = 2048)
    private String url;

    @Size(max = 255)
    private String title;

    private UUID topicId;
}
