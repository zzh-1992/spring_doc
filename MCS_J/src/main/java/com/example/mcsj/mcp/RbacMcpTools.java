package com.example.mcsj.mcp;

import com.example.mcsj.model.BucketRecord;
import com.example.mcsj.model.PersonOwnerRecord;
import com.example.mcsj.model.PersonaRecord;
import com.example.mcsj.service.RbacQueryService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RbacMcpTools {

    private final RbacQueryService queryService;

    public RbacMcpTools(RbacQueryService queryService) {
        this.queryService = queryService;
    }

    @Tool(description = "List RBAC personas. Optional filters: search text and type (BUCKET or SCHEMA).")
    public List<PersonaRecord> listPersonas(
            @ToolParam(description = "Optional search text matched against persona name, description, or owner", required = false)
            String search,
            @ToolParam(description = "Optional persona type filter: BUCKET or SCHEMA", required = false)
            String type) {
        McpToolLogging.invoke("listPersonas", "search", search, "type", type);
        List<PersonaRecord> result = queryService.listPersonas(search, type);
        McpToolLogging.complete("listPersonas", "count=" + result.size(),
                "names=" + result.stream().map(PersonaRecord::name).collect(Collectors.joining(", ")));
        return result;
    }

    @Tool(description = "Get one persona by exact name, including linked buckets and schemas.")
    public PersonaRecord getPersona(
            @ToolParam(description = "Persona name, e.g. REPORTING_ANALYST", required = true)
            String name) {
        McpToolLogging.invoke("getPersona", "name", name);
        PersonaRecord result = queryService.getPersona(name)
                .orElseThrow(() -> McpToolLogging.notFound("getPersona", "Persona not found: " + name));
        McpToolLogging.complete("getPersona", "name=" + result.name(), "type=" + result.type(),
                "bucketCount=" + result.buckets().size(), "schemaCount=" + result.schemas().size());
        return result;
    }

    @Tool(description = "List users (person owners) and the personas assigned to each user.")
    public List<PersonOwnerRecord> listPersonOwners(
            @ToolParam(description = "Optional search text matched against username, display name, department, email, or persona", required = false)
            String search) {
        McpToolLogging.invoke("listPersonOwners", "search", search);
        List<PersonOwnerRecord> result = queryService.listPersonOwners(search);
        McpToolLogging.complete("listPersonOwners", "count=" + result.size(),
                "usernames=" + result.stream().map(PersonOwnerRecord::username).collect(Collectors.joining(", ")));
        return result;
    }

    @Tool(description = "List users who are assigned a given persona.")
    public List<PersonOwnerRecord> getUsersByPersona(
            @ToolParam(description = "Persona name, e.g. AUDIT_REVIEWER", required = true)
            String personaName) {
        McpToolLogging.invoke("getUsersByPersona", "personaName", personaName);
        List<PersonOwnerRecord> owners = queryService.listOwnersByPersona(personaName);
        if (owners.isEmpty() && queryService.getPersona(personaName).isEmpty()) {
            throw McpToolLogging.notFound("getUsersByPersona", "Persona not found: " + personaName);
        }
        McpToolLogging.complete("getUsersByPersona", "personaName=" + personaName, "userCount=" + owners.size(),
                "usernames=" + owners.stream().map(PersonOwnerRecord::username).collect(Collectors.joining(", ")));
        return owners;
    }

    @Tool(description = "Get the business owner contact for a persona.")
    public Map<String, String> getPersonaOwner(
            @ToolParam(description = "Persona name, e.g. CCP_STORAGE_OPERATOR", required = true)
            String personaName) {
        McpToolLogging.invoke("getPersonaOwner", "personaName", personaName);
        PersonaRecord persona = queryService.getPersona(personaName)
                .orElseThrow(() -> McpToolLogging.notFound("getPersonaOwner", "Persona not found: " + personaName));
        Map<String, String> result = new LinkedHashMap<>();
        result.put("persona", persona.name());
        result.put("owner", persona.owner());
        result.put("type", persona.type());
        McpToolLogging.complete("getPersonaOwner", "persona=" + persona.name(), "owner=" + persona.owner(), "type=" + persona.type());
        return result;
    }

    @Tool(description = "Get one user and the personas assigned to that user.")
    public PersonOwnerRecord getPersonOwner(
            @ToolParam(description = "Username, e.g. alice", required = true)
            String username) {
        McpToolLogging.invoke("getPersonOwner", "username", username);
        PersonOwnerRecord result = queryService.getPersonOwner(username)
                .orElseThrow(() -> McpToolLogging.notFound("getPersonOwner", "User not found: " + username));
        McpToolLogging.complete("getPersonOwner", "username=" + result.username(), "personas=" + String.join(", ", result.personas()));
        return result;
    }

    @Tool(description = "List object-storage buckets. Optional filters: market and persona.")
    public List<BucketRecord> listBuckets(
            @ToolParam(description = "Optional market filter, e.g. CCP or Cloudbian", required = false)
            String market,
            @ToolParam(description = "Optional persona filter, e.g. CCP_STORAGE_OPERATOR", required = false)
            String persona) {
        McpToolLogging.invoke("listBuckets", "market", market, "persona", persona);
        List<BucketRecord> result = queryService.listBuckets(market, persona);
        McpToolLogging.complete("listBuckets", "count=" + result.size(),
                "names=" + result.stream().map(BucketRecord::name).collect(Collectors.joining(", ")));
        return result;
    }

    @Tool(description = "Get one bucket by exact bucket name.")
    public BucketRecord getBucket(
            @ToolParam(description = "Bucket name, e.g. artifacts-prod", required = true)
            String name) {
        McpToolLogging.invoke("getBucket", "name", name);
        BucketRecord result = queryService.getBucket(name)
                .orElseThrow(() -> McpToolLogging.notFound("getBucket", "Bucket not found: " + name));
        McpToolLogging.complete("getBucket", "name=" + result.name(), "market=" + result.market(), "cluster=" + result.cluster());
        return result;
    }
}
