package com.example.mcsj.model;

import java.util.Set;

public record BucketRecord(
        Long id,
        String name,
        String market,
        String supplier,
        String contract,
        String cluster,
        String env,
        String type,
        Set<String> personas
) {
}
