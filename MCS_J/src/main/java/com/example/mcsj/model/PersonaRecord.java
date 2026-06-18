package com.example.mcsj.model;

import java.util.List;

public record PersonaRecord(
        Long id,
        String name,
        String type,
        String description,
        String owner,
        List<String> buckets,
        List<String> schemas
) {
}
