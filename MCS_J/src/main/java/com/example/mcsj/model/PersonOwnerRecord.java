package com.example.mcsj.model;

import java.util.List;

public record PersonOwnerRecord(
        Long id,
        String username,
        String displayName,
        String department,
        String email,
        List<String> personas
) {
}
