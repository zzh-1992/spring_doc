package com.example.mcsj.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class RootController {

    @GetMapping("/")
    public Map<String, Object> home() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("name", "MCS-J RBAC MCP Server");
        info.put("mcpEndpoint", "/mcp");
        info.put("health", "/actuator/health");
        info.put("restApi", Map.of(
                "personas", "/api/personas",
                "personOwners", "/api/person-owners",
                "buckets", "/api/buckets"
        ));
        info.put("mcpTools", new String[] {
                "listPersonas",
                "getPersona",
                "listPersonOwners",
                "getUsersByPersona",
                "getPersonaOwner",
                "getPersonOwner",
                "listBuckets",
                "getBucket"
        });
        return info;
    }
}
