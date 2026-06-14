export type CrawlJobStatus = 'QUEUED' | 'RUNNING' | 'COMPLETED' | 'FAILED'
export type CrawlActivityType = 'DISCOVERING_SITEMAP' | 'IMPORTING' | 'RETRYING' | 'SKIPPING' | 'FAILED'

export interface CrawlJobStartResponse {
  jobId: string
  status: CrawlJobStatus
}

export interface CrawlActivityItem {
  url: string
  action: CrawlActivityType
  title?: string | null
  error?: string | null
  retryAttempt?: number | null
  retryMax?: number | null
  at: string
}

export interface CrawlJobResult {
  seedUrl: string
  pathPrefix: string
  discoveredCount: number
  importedCount: number
  skippedCount: number
  failedCount: number
}

export interface CrawlJobStatusResponse {
  jobId: string
  status: CrawlJobStatus
  percent: number
  seedUrl: string
  maxPages: number
  currentUrl?: string | null
  currentAction?: CrawlActivityType | null
  discoveredCount: number
  importedCount: number
  skippedCount: number
  failedCount: number
  processedCount: number
  recentActivities: CrawlActivityItem[]
  errorMessage?: string | null
  result?: CrawlJobResult | null
}
