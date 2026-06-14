package com.example.springdoc.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class AskRequest {

    @NotBlank
    @Size(max = 4000)
    private String question;

    private UUID sessionId;

    private UUID topicId;

    private UUID documentId;
}
