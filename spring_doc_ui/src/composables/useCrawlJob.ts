import { onUnmounted, ref } from 'vue'
import { getCrawlJobStatus, startCrawlJob } from '../api'
import type { CrawlJobStatusResponse } from '../types'

const POLL_INTERVAL_MS = 1000

function sleep(ms: number) {
  return new Promise((resolve) => setTimeout(resolve, ms))
}

export function useCrawlJob() {
  const crawlStatus = ref<CrawlJobStatusResponse | null>(null)
  const crawling = ref(false)
  let stopPolling = false

  onUnmounted(() => {
    stopPolling = true
  })

  async function runCrawl(
    seedUrl: string,
    topicId?: string | null,
    pathPrefix?: string,
    maxPages?: number,
    skipExisting = true,
    onTick?: (status: CrawlJobStatusResponse) => void
  ) {
    crawling.value = true
    crawlStatus.value = null
    stopPolling = false

    try {
      const started = await startCrawlJob(seedUrl, topicId, pathPrefix, maxPages, skipExisting)
      while (!stopPolling) {
        const status = await getCrawlJobStatus(started.jobId)
        crawlStatus.value = status
        onTick?.(status)

        if (status.status === 'COMPLETED' || status.status === 'FAILED') {
          return status
        }
        await sleep(POLL_INTERVAL_MS)
      }
      return crawlStatus.value
    } finally {
      crawling.value = false
    }
  }

  function cancelPolling() {
    stopPolling = true
  }

  return {
    crawlStatus,
    crawling,
    runCrawl,
    cancelPolling
  }
}
