import type {
  AskResponse,
  ChatMessage,
  ChatSession,
  CrawlJobStartResponse,
  CrawlJobStatusResponse,
  CrawlResponse,
  DocumentItem,
  Topic
} from './types'

const API_BASE = import.meta.env.VITE_API_BASE
  || (typeof window !== 'undefined' ? window.location.origin : 'http://localhost:8090')

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const response = await fetch(`${API_BASE}${path}`, options)
  if (!response.ok) {
    let detail = response.statusText
    try {
      const body = await response.json()
      detail = body.detail || body.message || detail
    } catch {
      // ignore parse errors
    }
    throw new Error(detail)
  }
  if (response.status === 204) {
    return undefined as T
  }
  return response.json() as Promise<T>
}

export function listTopics(): Promise<Topic[]> {
  return request<Topic[]>('/api/topics')
}

export function createTopic(name: string, description?: string): Promise<Topic> {
  return request<Topic>('/api/topics', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ name, description })
  })
}

export function listDocuments(topicId?: string | null): Promise<DocumentItem[]> {
  const query = topicId ? `?topicId=${encodeURIComponent(topicId)}` : ''
  return request<DocumentItem[]>(`/api/documents${query}`)
}

export function importUrl(url: string, topicId?: string | null, title?: string): Promise<DocumentItem> {
  return request<DocumentItem>('/api/documents/import-url', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ url, title, topicId: topicId || undefined })
  })
}

export function importContent(
  content: string,
  topicId?: string | null,
  title?: string,
  sourceUrl?: string
): Promise<DocumentItem> {
  return request<DocumentItem>('/api/documents/import-content', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      content,
      title: title || undefined,
      sourceUrl: sourceUrl || undefined,
      topicId: topicId || undefined
    })
  })
}

export interface UploadProgress {
  loaded: number
  total: number
  percent: number
}

export function uploadDocument(file: File, topicId?: string | null): Promise<DocumentItem> {
  return uploadDocumentWithProgress(file, topicId)
}

export function uploadDocumentWithProgress(
  file: File,
  topicId?: string | null,
  onProgress?: (progress: UploadProgress) => void
): Promise<DocumentItem> {
  return new Promise((resolve, reject) => {
    const formData = new FormData()
    formData.append('file', file)
    const query = topicId ? `?topicId=${encodeURIComponent(topicId)}` : ''
    const xhr = new XMLHttpRequest()
    xhr.open('POST', `${API_BASE}/api/documents/upload${query}`)

    xhr.upload.addEventListener('progress', (event) => {
      if (!event.lengthComputable || !onProgress) {
        return
      }
      onProgress({
        loaded: event.loaded,
        total: event.total,
        percent: Math.min(100, Math.round((event.loaded / event.total) * 100))
      })
    })

    xhr.addEventListener('load', () => {
      if (xhr.status >= 200 && xhr.status < 300) {
        try {
          resolve(JSON.parse(xhr.responseText) as DocumentItem)
        } catch {
          reject(new Error('Invalid response'))
        }
        return
      }

      let detail = xhr.statusText
      try {
        const body = JSON.parse(xhr.responseText) as { detail?: string; message?: string }
        detail = body.detail || body.message || detail
      } catch {
        // ignore parse errors
      }
      reject(new Error(detail))
    })

    xhr.addEventListener('error', () => reject(new Error('Network error')))
    xhr.addEventListener('abort', () => reject(new Error('Upload cancelled')))
    xhr.send(formData)
  })
}

export function startCrawlJob(
  seedUrl: string,
  topicId?: string | null,
  pathPrefix?: string,
  maxPages?: number,
  skipExisting = true
): Promise<CrawlJobStartResponse> {
  return request<CrawlJobStartResponse>('/api/documents/crawl', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ seedUrl, pathPrefix, maxPages, topicId: topicId || undefined, skipExisting })
  })
}

export function getCrawlJobStatus(jobId: string): Promise<CrawlJobStatusResponse> {
  return request<CrawlJobStatusResponse>(`/api/documents/crawl/jobs/${encodeURIComponent(jobId)}`)
}

/** @deprecated Use startCrawlJob + getCrawlJobStatus for progress tracking */
export function crawlDocuments(
  seedUrl: string,
  topicId?: string | null,
  pathPrefix?: string,
  maxPages?: number,
  skipExisting = true
): Promise<CrawlResponse> {
  return request<CrawlResponse>('/api/documents/crawl/sync', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ seedUrl, pathPrefix, maxPages, topicId: topicId || undefined, skipExisting })
  })
}

export function refreshDocument(id: string): Promise<DocumentItem> {
  return request<DocumentItem>(`/api/documents/${id}/refresh`, { method: 'POST' })
}

export function deleteDocument(id: string): Promise<void> {
  return request<void>(`/api/documents/${id}`, { method: 'DELETE' })
}

export interface TopicClearResponse {
  topicId: string
  topicName: string
  deletedCount: number
}

export function clearTopicIndexes(topicId: string): Promise<TopicClearResponse> {
  return request<TopicClearResponse>(`/api/documents/by-topic/${encodeURIComponent(topicId)}`, {
    method: 'DELETE'
  })
}

export function createSession(title?: string): Promise<ChatSession> {
  return request<ChatSession>('/api/chat/sessions', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(title ? { title } : {})
  })
}

export function listMessages(sessionId: string): Promise<ChatMessage[]> {
  return request<ChatMessage[]>(`/api/chat/sessions/${sessionId}/messages`)
}

export function askQuestion(
  question: string,
  topicId?: string | null,
  sessionId?: string | null,
  documentId?: string | null
): Promise<AskResponse> {
  return request<AskResponse>('/api/chat/ask', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      question,
      topicId: topicId || undefined,
      sessionId: sessionId || undefined,
      documentId: documentId || undefined
    })
  })
}
