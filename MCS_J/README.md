# MCS-J — RBAC MCP Server

Standalone Spring Boot service that exposes hardcoded RBAC sample data through **MCP (Model Context Protocol)** tools and a REST API for local development.

Used by [Spring Doc AI](../) when the chat topic is **RBAC**.

## Quick start

```bash
cd MCS_J
mvn spring-boot:run
```

- Base URL: `http://localhost:8091`
- MCP endpoint: `http://localhost:8091/mcp` (Streamable HTTP)
- Health: `http://localhost:8091/actuator/health`

## Project layout

```
MCS_J/
├── pom.xml
├── README.md
└── src/main/java/com/example/mcsj/
    ├── McsJApplication.java          # Entry point
    ├── config/McpToolConfig.java     # Registers @Tool beans for MCP
    ├── data/HardcodedRbacData.java   # In-memory sample data + filters
    ├── mcp/
    │   ├── McpToolLogging.java       # Tool invoke/complete/fail logs
    │   └── RbacMcpTools.java         # 8 MCP tools
    ├── model/                        # PersonaRecord, PersonOwnerRecord, BucketRecord
    ├── service/RbacQueryService.java # Read-only query facade
    └── web/                          # REST controllers for manual testing
```

## MCP tools

| Tool | Parameters | Description |
|------|------------|-------------|
| `listPersonas` | `search?`, `type?` | List personas (BUCKET / SCHEMA) |
| `getPersona` | `name` | Persona detail with buckets & schemas |
| `listPersonOwners` | `search?` | All users and their personas |
| `getUsersByPersona` | `personaName` | Users assigned to a persona |
| `getPersonaOwner` | `personaName` | Business owner email for a persona |
| `getPersonOwner` | `username` | One user and assigned personas |
| `listBuckets` | `market?`, `persona?` | Storage buckets |
| `getBucket` | `name` | Single bucket detail |

## Tool logging

Each MCP tool logs parameters and result summaries at INFO level:

```
MCP tool invoke [listPersonas] params: {search=null, type=BUCKET}
MCP tool complete [listPersonas] result: count=4, names=CCP_BACKUP_VIEWER, ...
MCP tool failed [getPersona] error: Persona not found: UNKNOWN
```

Configure in `application.yml`:

```yaml
logging:
  level:
    com.example.mcsj.mcp: INFO
```

## REST API (manual testing)

```bash
curl http://localhost:8091/
curl http://localhost:8091/api/personas
curl http://localhost:8091/api/personas/REPORTING_ANALYST
curl http://localhost:8091/api/personas/AUDIT_REVIEWER/users
curl http://localhost:8091/api/person-owners/alice
curl "http://localhost:8091/api/buckets?market=CCP"
```

## Connect from Spring Doc AI

In the main project's `application.yml`:

```yaml
spring:
  ai:
    mcp:
      client:
        streamable-http:
          connections:
            mcs-j:
              url: http://localhost:8091

app:
  mcp:
    rbac-topic-name: RBAC
```

## Sample data

| Entity | Count | Notes |
|--------|-------|-------|
| Personas | 8 | 4 BUCKET + 4 SCHEMA (from RBAC docs) |
| Users | 6 | alice, bob, carol, dave, eve, frank |
| Buckets | 7 | CCP and Cloudbian markets |

All data is hardcoded in `HardcodedRbacData.java` — no database required.
