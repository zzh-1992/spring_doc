export type DocumentSourceType = 'UPLOAD' | 'URL' | 'PASTE'
export type DocumentStatus = 'PENDING' | 'INDEXING' | 'INDEXED' | 'FAILED'
export type MessageRole = 'USER' | 'ASSISTANT'

export interface Topic {
  id: string
  name: string
  description?: string | null
  documentCount: number
  createdAt: string
}

export interface DocumentItem {
  id: string
  topicId?: string | null
  topicName?: string | null
  title: string
  sourceType: DocumentSourceType
  sourceUrl?: string | null
  status: DocumentStatus
  chunkCount?: number | null
  lastFetchedAt?: string | null
  createdAt: string
  errorMessage?: string | null
}

export interface Citation {
  source: string
  excerpt: string
}

export type AnswerMode = 'RAG' | 'TOOL' | 'HYBRID'

export interface ToolInvocation {
  name: string
  arguments?: string | null
}

export interface StructuredPayload {
  type: string
  data: unknown
}

export interface AskResponse {
  sessionId?: string | null
  answer: string
  citations: Citation[]
  mode?: AnswerMode
  toolCalls?: ToolInvocation[]
  structured?: StructuredPayload | null
}

export interface ChatMessage {
  id: string
  role: MessageRole
  content: string
  citations?: string | null
  createdAt: string
}

export interface ChatSession {
  id: string
  title: string
  createdAt: string
}

export interface CrawlResponse {
  seedUrl: string
  pathPrefix: string
  discoveredCount: number
  importedCount: number
  skippedCount: number
  failedCount: number
  imported: DocumentItem[]
  failures: Array<{ url: string; error: string }>
}

export type { CrawlActivityItem, CrawlActivityType, CrawlJobResult, CrawlJobStartResponse, CrawlJobStatus, CrawlJobStatusResponse } from './crawl'

export interface UiMessage {
  id: string
  role: 'user' | 'assistant'
  content: string
  citations?: Citation[]
  mode?: AnswerMode
  toolCalls?: ToolInvocation[]
  structured?: StructuredPayload | null
  pending?: boolean
}

export interface TopicPreset {
  importUrl: string
  crawlSeedUrl: string
  crawlPathPrefix: string
}

export const TOPIC_PRESETS: Record<string, TopicPreset> = {
  Spring: {
    importUrl: 'https://docs.spring.io/spring-boot/index.html',
    crawlSeedUrl: 'https://docs.spring.io/spring-boot/index.html',
    crawlPathPrefix: '/spring-boot/'
  },
  Trino: {
    importUrl: 'https://trino.io/docs/current/index.html',
    crawlSeedUrl: 'https://trino.io/docs/current/index.html',
    crawlPathPrefix: '/docs/current/'
  },
  PostgreSQL: {
    importUrl: 'https://doxygen.postgresql.org/files.html',
    crawlSeedUrl: 'https://doxygen.postgresql.org/files.html',
    crawlPathPrefix: '/'
  },
  RBAC: {
    importUrl: '',
    crawlSeedUrl: '',
    crawlPathPrefix: ''
  }
}
