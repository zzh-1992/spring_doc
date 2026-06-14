# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Overview

Spring Doc AI — a RAG-powered documentation assistant. Users ingest documentation (file upload, URL import, paste, or site crawl) into a pgvector-backed knowledge base, then ask questions via chat. Answers include inline citations sourced from the indexed documents.

**Stack**: Spring Boot 3.4.5 (Java 17) + Vue 3 (TypeScript) + PostgreSQL/pgvector + Alibaba DashScope LLM

## Commands

### Infrastructure
```bash
# Start PostgreSQL + pgvector (required before running the app)
docker compose up -d

# Stop database
docker compose down
```

### Backend (port 8090)
```bash
# Build and run all tests
./mvnw clean test

# Run a single test class
./mvnw test -Dtest=WebContentExtractorTest

# Start the Spring Boot app
./mvnw spring-boot:run

# Build JAR (skip tests)
./mvnw clean package -DskipTests
```

### Frontend (port 5174, proxies /api → localhost:8090)
```bash
cd spring_doc_ui
npm run dev      # Dev server with HMR
npm run build    # Production build → dist/
npm run preview  # Preview production build
```

## Architecture

### Backend layers

- **`controller/`** — REST controllers: `DocumentController` (document CRUD, crawl, import), `ChatController` (sessions + Q&A), `TopicController` (topic management)
- **`service/`** — Core business logic:
  - `DocumentIngestionService` — Ingests documents from files (Tika), URLs (Jsoup), or pasted content, chunks with `TokenTextSplitter`, stores in pgvector
  - `RagService` — Retrieves top-K chunks via vector similarity, re-ranks with `DocumentRetrievalRanker`, calls DashScope LLM to generate answers with citations
  - `ChatService` — Session-scoped conversations; persists Q&A pairs and serialized citations
  - `SiteCrawlService` — Parallel web crawler with `ConcurrentLinkedQueue`-based worker pool; sitemap discovery, URL normalization, duplicate detection, link following constrained by path prefix and file extension filters
  - `AsyncCrawlExecutor` — `@Async` wrapper for async crawl jobs with progress tracking via `CrawlProgress`/`CrawlJobStore` (in-memory)
  - `WebContentExtractor` — Extracts main content from HTML using CSS selector priority heuristics, with up to 3 retries on failure
  - `TopicService` — Topic CRUD; bootstraps "Spring" and "Trino" default topics on startup (`TopicBootstrap`)
- **`entity/`** — JPA entities: `DocumentEntity`, `TopicEntity`, `ChatSession`, `ChatMessage`
- **`dto/`** — Request/response DTOs; `DtoMapper` centralizes entity→DTO conversion
- **`model/`** — Enums: `DocumentSourceType` (UPLOAD/URL/PASTE), `DocumentStatus`, `CrawlJobStatus`, `MessageRole`
- **`config/`** — `AppConfig` wires `ChatClient`, `RagService`, CORS, async thread pools; `AppProperties` binds `app.*` from YAML; `TopicBootstrap` ensures default topics exist

### Frontend structure (`spring_doc_ui/src/`)

- **`views/`** — `DocumentsPage.vue` (document library + import/crawl), `ChatPage.vue` (chat UI with topic/document scoping)
- **`components/`** — `ChatPanel`, `DocumentPanel`, `TopicSelector`, `CrawlProgressPanel`, `MarkdownContent`, `CitationList`, `TopbarSettings`
- **`composables/`** — `useI18n` (zh/en translations), `useSettings` (localStorage-persisted settings), `useTopics`, `useCrawlJob`
- **`api.ts`** — Typed HTTP client wrapping `fetch()` for all backend endpoints
- **`router.ts`** — Two routes: `/` (documents), `/chat` (chat)

### Key design decisions

- **Vector store filtering**: `VectorFilterUtil.build(topicId, documentId)` generates pgvector metadata filter expressions; retrieval scopes to a topic or single document
- **Content deduplication**: `ContentHashUtil.sha256()` on combined text; `CrawlUrlUtil.urlVariants()` handles trailing-slash and index.html variants
- **Crawl resilience**: `HtmlFetchContext` is a `ThreadLocal`-based listener pattern that notifies crawl progress of retries; `WebPageFetcher` uses browser-mimicking User-Agent and referer headers
- **i18n**: Messages stored in `i18n/messages.ts` keyed by locale; `useI18n` composable exposes `t()` and `locale` ref; toggling locale re-mounts `<RouterView>`
- **No auth/security layer** — this is a local development tool; CORS allows all origins on `/api/**`

### Configuration

- `application.yml` — Datasource (PostgreSQL on localhost:5433), DashScope API key from `DASHSCOPE_API_KEY` env var, chunk size/overlap, RAG top-K, crawl limits, allowed/blocked URL schemes and hosts
- `AppProperties` — Type-safe `@ConfigurationProperties(prefix = "app")` with nested classes for document, rag, crawl, url-import settings
- Frontend uses `VITE_API_BASE` env var or falls back to `window.location.origin`

### Testing

- H2 in-memory database for tests (no PostgreSQL dependency at test time)
- Tests cover: `UrlValidationService`, `WebContentExtractor` (unit + retry), `WebPageFetcher`, `WebPageTitleService`, `CrawlProgress`, `CrawlUrlUtil`, `DocumentRetrievalRanker`
