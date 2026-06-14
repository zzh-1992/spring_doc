<template>
  <section v-if="status" class="crawl-progress">
    <div class="progress-header">
      <strong>{{ phaseLabel }}</strong>
      <span class="percent">{{ status.percent }}%</span>
    </div>

    <div class="progress-track" role="progressbar" :aria-valuenow="status.percent" aria-valuemin="0" aria-valuemax="100">
      <div class="progress-fill" :style="{ width: `${status.percent}%` }" />
    </div>

    <p v-if="status.currentUrl" class="current-url">
      <span class="current-label">{{ currentActionLabel }}</span>
      {{ status.currentUrl }}
    </p>

    <div class="stats">
      <span>{{ t('crawl.statDiscovered', { count: status.discoveredCount }) }}</span>
      <span>{{ t('crawl.statImported', { count: status.importedCount }) }}</span>
      <span>{{ t('crawl.statSkipped', { count: status.skippedCount }) }}</span>
      <span>{{ t('crawl.statFailed', { count: status.failedCount }) }}</span>
      <span>{{ t('crawl.statProgress', { processed: status.processedCount, target: targetCount }) }}</span>
    </div>

    <ul v-if="status.recentActivities.length" class="activity-list">
      <li v-for="(item, index) in status.recentActivities" :key="`${item.url}-${index}`" class="activity-item">
        <span class="activity-badge" :class="activityClass(item.action)">{{ activityLabel(item) }}</span>
        <div class="activity-body">
          <span class="activity-title">{{ item.title || item.url }}</span>
          <span v-if="item.title" class="activity-url">{{ item.url }}</span>
          <span v-if="item.error" class="activity-error">{{ item.error }}</span>
        </div>
      </li>
    </ul>

    <p v-if="status.status === 'FAILED' && status.errorMessage" class="progress-error">
      {{ status.errorMessage }}
    </p>
  </section>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from '../composables/useI18n'
import type { CrawlActivityItem, CrawlActivityType, CrawlJobStatusResponse } from '../types'

const { t } = useI18n()

const props = defineProps<{
  status: CrawlJobStatusResponse | null
}>()

const targetCount = computed(() => {
  if (!props.status) return 0
  return Math.min(props.status.maxPages, Math.max(props.status.discoveredCount, 1))
})

const phaseLabel = computed(() => {
  if (!props.status) return ''
  switch (props.status.status) {
    case 'QUEUED':
      return t('crawl.queued')
    case 'RUNNING':
      if (props.status.currentAction === 'RETRYING') {
        const retryActivity = props.status.recentActivities.find((item) => item.action === 'RETRYING')
        if (retryActivity) {
          return activityLabel(retryActivity)
        }
      }
      return props.status.currentAction === 'DISCOVERING_SITEMAP'
        ? t('crawl.discovering')
        : t('crawl.running')
    case 'COMPLETED':
      return t('crawl.completed')
    case 'FAILED':
      return t('crawl.failed')
    default:
      return t('crawl.default')
  }
})

const currentActionLabel = computed(() => {
  if (!props.status?.currentAction) return t('crawl.currentPage')
  const retryActivity = props.status.recentActivities.find((item) => item.action === 'RETRYING')
  if (props.status.currentAction === 'RETRYING' && retryActivity) {
    return activityLabel(retryActivity) + ':'
  }
  return activityLabel({ action: props.status.currentAction }) + ':'
})

function activityLabel(item: Pick<CrawlActivityItem, 'action' | 'retryAttempt' | 'retryMax'>) {
  switch (item.action) {
    case 'DISCOVERING_SITEMAP':
      return t('crawl.actionDiscovering')
    case 'IMPORTING':
      return t('crawl.actionImporting')
    case 'RETRYING':
      return t('crawl.actionRetrying', {
        attempt: item.retryAttempt ?? 1,
        max: item.retryMax ?? 3
      })
    case 'SKIPPING':
      return t('crawl.actionSkipping')
    case 'FAILED':
      return t('crawl.actionFailed')
    default:
      return item.action
  }
}

function activityClass(action: CrawlActivityType) {
  return action.toLowerCase()
}
</script>

<style scoped>
.crawl-progress {
  margin-bottom: 12px;
  padding: 12px;
  border: 1px solid var(--spring-border);
  border-radius: 8px;
  background: var(--spring-soft-bg-2);
}

.progress-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  font-size: 0.92rem;
}

.percent {
  color: var(--spring-green-dark);
  font-weight: 700;
}

.progress-track {
  height: 8px;
  border-radius: 999px;
  background: var(--spring-progress-track);
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, var(--spring-green), var(--spring-green-dark));
  transition: width 0.35s ease;
}

.current-url {
  margin: 10px 0 0;
  font-size: 0.8rem;
  color: var(--spring-muted);
  word-break: break-all;
}

.current-label {
  color: var(--spring-green-dark);
  font-weight: 600;
}

.stats {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 10px;
  font-size: 0.8rem;
  color: var(--spring-muted);
}

.activity-list {
  list-style: none;
  margin: 12px 0 0;
  padding: 0;
  max-height: 180px;
  overflow: auto;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.activity-item {
  display: flex;
  gap: 8px;
  align-items: flex-start;
  padding: 8px;
  border-radius: 6px;
  background: var(--spring-elevated-bg);
  border: 1px solid var(--spring-activity-border);
}

.activity-badge {
  flex-shrink: 0;
  font-size: 0.68rem;
  padding: 2px 6px;
  border-radius: 999px;
  text-transform: uppercase;
  background: var(--spring-badge-bg);
  color: var(--spring-muted);
}

.activity-badge.importing,
.activity-badge.discovering_sitemap,
.activity-badge.retrying {
  background: var(--spring-info-bg);
  color: var(--spring-info);
}

.activity-badge.skipping {
  background: var(--spring-soft-bg);
  color: var(--spring-muted);
}

.activity-badge.failed {
  background: var(--spring-danger-hover-bg);
  color: var(--spring-danger);
}

.activity-body {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.activity-title,
.activity-url,
.activity-error {
  font-size: 0.78rem;
  word-break: break-all;
}

.activity-title {
  color: var(--spring-text);
  font-weight: 600;
}

.activity-url {
  color: var(--spring-muted);
}

.activity-error {
  color: var(--spring-danger);
}

.progress-error {
  margin: 10px 0 0;
  color: var(--spring-danger);
  font-size: 0.85rem;
}
</style>
