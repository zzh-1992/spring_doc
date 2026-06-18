<template>
  <section class="panel documents-panel">
    <header class="panel-header">
      <div>
        <p class="panel-count">
          {{ t('documents.count', { topic: currentTopicLabel, count: documents.length }) }}
        </p>
      </div>
      <div class="panel-actions">
        <button
          class="btn danger ghost"
          :disabled="loading || clearing || !selectedTopicId || documents.length === 0"
          @click="handleClearTopic"
        >
          {{ t('documents.clearTopic') }}
        </button>
        <button class="btn ghost" :disabled="loading" @click="loadDocuments">{{ t('documents.refresh') }}</button>
      </div>
    </header>

    <div class="actions">
      <form class="action-form" @submit.prevent="handleImportUrl">
        <input v-model="importUrlInput" type="url" :placeholder="t('documents.importUrlPlaceholder')" required />
        <button class="btn" type="submit" :disabled="importing">{{ t('documents.import') }}</button>
      </form>

      <form class="action-form crawl-form" @submit.prevent="handleCrawl">
        <input v-model="crawlSeedUrl" type="url" :placeholder="t('documents.crawlSeedPlaceholder')" required />
        <input v-model="crawlPathPrefix" type="text" :placeholder="t('documents.crawlPrefixPlaceholder')" />
        <input
          v-model.number="crawlMaxPages"
          type="number"
          min="1"
          max="20000000"
          :title="t('documents.crawlMaxPagesTitle')"
        />
        <label class="skip-existing">
          <input v-model="crawlSkipExisting" type="checkbox" />
          {{ t('documents.skipExisting') }}
        </label>
        <button class="btn secondary" type="submit" :disabled="crawling">{{ t('documents.crawl') }}</button>
      </form>

      <label class="upload-btn btn secondary" :class="{ uploading }">
        <span v-if="uploading" class="upload-spinner" aria-hidden="true" />
        {{ uploading ? t('documents.uploading') : t('documents.upload') }}
        <input type="file" hidden :disabled="uploading" @change="handleUpload" />
      </label>

      <button type="button" class="btn ghost paste-toggle" @click="showPasteForm = !showPasteForm">
        {{ t('documents.pasteToggle') }}
      </button>

      <form v-if="showPasteForm" class="paste-form" @submit.prevent="handleImportPaste">
        <p class="paste-hint">{{ t('documents.pasteHint') }}</p>
        <input v-model="pasteTitle" type="text" :placeholder="t('documents.pasteTitlePlaceholder')" />
        <input v-model="pasteSourceUrl" type="url" :placeholder="t('documents.pasteSourceUrlPlaceholder')" />
        <textarea
          v-model="pasteContent"
          rows="8"
          :placeholder="t('documents.pasteContentPlaceholder')"
          required
        />
        <button class="btn secondary" type="submit" :disabled="importingPaste || !pasteContent.trim()">
          {{ importingPaste ? t('chat.sending') : t('documents.pasteImport') }}
        </button>
      </form>
    </div>

    <div v-if="uploading && uploadFileName" class="upload-progress">
      <div class="upload-progress-header">
        <strong>{{ uploadPhase === 'processing' ? t('documents.uploadProcessing') : t('documents.uploading') }}</strong>
        <span class="upload-percent">{{ uploadPercent }}%</span>
      </div>
      <div
        class="progress-track"
        role="progressbar"
        :aria-valuenow="uploadPercent"
        aria-valuemin="0"
        aria-valuemax="100"
      >
        <div class="progress-fill" :style="{ width: `${uploadPercent}%` }" />
      </div>
      <p class="upload-progress-meta">
        <span class="upload-file-name">{{ uploadFileName }}</span>
        <span v-if="uploadSizeLabel">{{ uploadSizeLabel }}</span>
      </p>
    </div>

    <CrawlProgressPanel v-if="crawlStatus" :status="crawlStatus" />

    <div v-if="importing && importUrlInput" class="import-progress">
      <div class="import-progress-header">
        <strong>{{ t('documents.importingUrl') }}</strong>
        <span class="import-spinner" aria-hidden="true" />
      </div>
      <p class="import-progress-url">{{ importUrlInput }}</p>
    </div>

    <p v-if="actionMessage" class="action-message">{{ actionMessage }}</p>
    <p v-if="error" class="error">{{ error }}</p>

    <div v-if="loading" class="state">{{ t('documents.loading') }}</div>
    <div v-else-if="documents.length === 0" class="state empty">{{ t('documents.empty') }}</div>

    <ul v-else class="document-list">
      <li
        v-for="doc in documents"
        :key="doc.id"
        class="document-item"
        :class="{ active: doc.id === selectedId }"
        @click="$emit('select', doc.id)"
      >
        <div class="doc-top">
          <strong>{{ doc.title }}</strong>
          <span class="badge" :class="statusClass(doc.status)">{{ doc.status }}</span>
        </div>
        <div class="doc-meta">
          <span v-if="doc.topicName" class="topic-badge">{{ doc.topicName }}</span>
          <span>{{ doc.sourceType }}</span>
          <span v-if="doc.chunkCount">· {{ doc.chunkCount }} chunks</span>
        </div>
        <p v-if="doc.sourceUrl" class="doc-url">{{ doc.sourceUrl }}</p>
        <p v-if="doc.errorMessage" class="doc-error">{{ doc.errorMessage }}</p>
        <div class="doc-actions" @click.stop>
          <button class="btn tiny" @click="$emit('ask', doc.id)">{{ t('documents.askChat') }}</button>
          <button
            v-if="doc.sourceType === 'URL'"
            class="btn tiny ghost"
            @click="handleRefresh(doc.id)"
          >
            {{ t('documents.refresh') }}
          </button>
          <button class="btn tiny danger" @click="handleDelete(doc.id)">{{ t('documents.delete') }}</button>
        </div>
      </li>
    </ul>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import {
  clearTopicIndexes,
  deleteDocument,
  importContent,
  importUrl as importUrlApi,
  listDocuments,
  refreshDocument,
  uploadDocumentWithProgress
} from '../api'
import CrawlProgressPanel from './CrawlProgressPanel.vue'
import { useCrawlJob } from '../composables/useCrawlJob'
import { useI18n } from '../composables/useI18n'
import { useToast } from '../composables/useToast'
import { useTopics } from '../composables/useTopics'
import type { DocumentItem, DocumentStatus } from '../types'
import { TOPIC_PRESETS as presets } from '../types'

defineProps<{
  selectedId: string | null
}>()

const emit = defineEmits<{
  select: [id: string | null]
  updated: []
  ask: [id: string]
}>()

const { t } = useI18n()
const { showToast } = useToast()
const { selectedTopicId, selectedTopic, loadTopics } = useTopics()

const MAX_UPLOAD_BYTES = 50 * 1024 * 1024

const documents = ref<DocumentItem[]>([])
const loading = ref(false)
const importing = ref(false)
const importingPaste = ref(false)
const uploading = ref(false)
const uploadFileName = ref('')
const uploadPercent = ref(0)
const uploadPhase = ref<'uploading' | 'processing'>('uploading')
const uploadSizeLabel = ref('')
const showPasteForm = ref(false)
const clearing = ref(false)
const error = ref('')
const actionMessage = ref('')
const { crawlStatus, crawling, runCrawl } = useCrawlJob()

const importUrlInput = ref('')
const crawlSeedUrl = ref('')
const crawlPathPrefix = ref('')
const crawlMaxPages = ref(100)
const crawlSkipExisting = ref(true)
const pasteTitle = ref('')
const pasteSourceUrl = ref('')
const pasteContent = ref('')

const currentTopicLabel = computed(() => selectedTopic()?.name ?? t('documents.noTopic'))

function applyTopicPreset() {
  const topicName = selectedTopic()?.name
  const preset = topicName ? presets[topicName] : undefined
  importUrlInput.value = preset?.importUrl ?? ''
  crawlSeedUrl.value = preset?.crawlSeedUrl ?? ''
  crawlPathPrefix.value = preset?.crawlPathPrefix ?? ''
}

watch(selectedTopicId, async () => {
  applyTopicPreset()
  await loadDocuments()
})

async function loadDocuments(silent = false) {
  if (!silent) {
    loading.value = true
  }
  error.value = ''
  try {
    documents.value = await listDocuments(selectedTopicId.value)
  } catch (e) {
    if (!silent) {
      error.value = e instanceof Error ? e.message : t('error.loadDocuments')
    }
  } finally {
    if (!silent) {
      loading.value = false
    }
  }
}

async function handleImportUrl() {
  importing.value = true
  error.value = ''
  actionMessage.value = ''
  try {
    await importUrlApi(importUrlInput.value, selectedTopicId.value)
    actionMessage.value = t('documents.importSuccess')
    await loadDocuments()
    emit('updated')
  } catch (e) {
    const message = e instanceof Error ? e.message : t('error.import')
    if (message.includes('412') || message.toLowerCase().includes('anti-bot')) {
      pasteSourceUrl.value = importUrlInput.value.trim()
      showPasteForm.value = true
      error.value = t('error.importBlockedUsePaste')
    } else {
      error.value = message
    }
  } finally {
    importing.value = false
  }
}

async function handleImportPaste() {
  importingPaste.value = true
  error.value = ''
  actionMessage.value = ''
  try {
    await importContent(
      pasteContent.value,
      selectedTopicId.value,
      pasteTitle.value || undefined,
      pasteSourceUrl.value || undefined
    )
    actionMessage.value = t('documents.pasteSuccess')
    pasteContent.value = ''
    await loadDocuments()
    emit('updated')
  } catch (e) {
    error.value = e instanceof Error ? e.message : t('error.pasteImport')
  } finally {
    importingPaste.value = false
  }
}

async function handleCrawl() {
  error.value = ''
  actionMessage.value = ''
  try {
    const result = await runCrawl(
      crawlSeedUrl.value,
      selectedTopicId.value,
      crawlPathPrefix.value || undefined,
      crawlMaxPages.value,
      crawlSkipExisting.value,
      async () => {
        await loadDocuments(true)
        emit('updated')
      }
    )
    if (!result) return
    if (result.status === 'COMPLETED' && result.result) {
      actionMessage.value = t('documents.crawlDone', {
        discovered: result.result.discoveredCount,
        imported: result.result.importedCount,
        skipped: result.result.skippedCount,
        failed: result.result.failedCount
      })
    } else if (result.status === 'FAILED') {
      error.value = result.errorMessage || t('error.crawl')
    }
    await loadDocuments()
    emit('updated')
  } catch (e) {
    error.value = e instanceof Error ? e.message : t('error.crawl')
  }
}

async function handleUpload(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return

  if (file.size > MAX_UPLOAD_BYTES) {
    const message = t('documents.uploadFileTooLarge')
    error.value = message
    showToast(message, 'error')
    input.value = ''
    return
  }

  uploading.value = true
  uploadFileName.value = file.name
  uploadPercent.value = 0
  uploadPhase.value = 'uploading'
  uploadSizeLabel.value = formatFileSize(file.size)
  error.value = ''
  actionMessage.value = ''

  try {
    await uploadDocumentWithProgress(file, selectedTopicId.value, (progress) => {
      uploadPercent.value = progress.percent
      if (progress.percent >= 100) {
        uploadPhase.value = 'processing'
      }
    })
    const successMessage = t('documents.uploadSuccess', { name: file.name })
    actionMessage.value = successMessage
    showToast(successMessage, 'success')
    await loadDocuments()
    emit('updated')
  } catch (e) {
    const message = e instanceof Error ? e.message : t('error.upload')
    error.value = message
    showToast(message, 'error')
  } finally {
    uploading.value = false
    uploadFileName.value = ''
    uploadPercent.value = 0
    uploadSizeLabel.value = ''
    uploadPhase.value = 'uploading'
    input.value = ''
  }
}

function formatFileSize(bytes: number) {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

async function handleRefresh(id: string) {
  error.value = ''
  try {
    await refreshDocument(id)
    await loadDocuments()
    emit('updated')
  } catch (e) {
    error.value = e instanceof Error ? e.message : t('error.refresh')
  }
}

async function handleClearTopic() {
  if (!selectedTopicId.value) return
  const topicName = selectedTopic()?.name ?? t('documents.currentTopic')
  const count = documents.value.length
  if (!confirm(t('documents.clearConfirm', { topic: topicName, count }))) {
    return
  }

  clearing.value = true
  error.value = ''
  actionMessage.value = ''
  try {
    const result = await clearTopicIndexes(selectedTopicId.value)
    actionMessage.value = t('documents.clearDone', {
      topic: result.topicName,
      count: result.deletedCount
    })
    emit('select', null)
    await loadDocuments()
    await loadTopics()
    emit('updated')
  } catch (e) {
    error.value = e instanceof Error ? e.message : t('error.clear')
  } finally {
    clearing.value = false
  }
}

async function handleDelete(id: string) {
  if (!confirm(t('error.deleteConfirm'))) return
  error.value = ''
  try {
    await deleteDocument(id)
    emit('select', null)
    await loadDocuments()
    emit('updated')
  } catch (e) {
    error.value = e instanceof Error ? e.message : t('error.delete')
  }
}

function statusClass(status: DocumentStatus) {
  return status.toLowerCase()
}

onMounted(async () => {
  applyTopicPreset()
  await loadDocuments()
})

defineExpose({ loadDocuments })
</script>

<style scoped>
.documents-panel {
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 16px;
}

.panel-actions {
  display: flex;
  gap: 8px;
  align-items: center;
}

.panel-header h2 {
  margin: 0;
  font-size: 1.2rem;
}

.panel-count {
  margin: 0;
  color: var(--spring-muted);
  font-size: 0.95rem;
  font-weight: 600;
}

.actions {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 12px;
}

.action-form {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 8px;
}

.crawl-form {
  grid-template-columns: 1fr 120px 72px auto auto;
}

.skip-existing {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 0.85rem;
  color: var(--spring-muted);
  white-space: nowrap;
}

.action-form input,
.upload-btn {
  width: 100%;
}

.upload-btn {
  position: relative;
  justify-content: center;
  cursor: pointer;
}

.upload-btn.uploading {
  opacity: 0.85;
  pointer-events: none;
}

.upload-spinner {
  width: 14px;
  height: 14px;
  border: 2px solid rgba(255, 255, 255, 0.35);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
  flex-shrink: 0;
}

.upload-progress {
  margin-bottom: 12px;
  padding: 12px;
  border: 1px solid var(--spring-border);
  border-radius: 8px;
  background: var(--spring-soft-bg-2);
}

.upload-progress-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  font-size: 0.92rem;
}

.upload-percent {
  font-weight: 700;
  color: var(--spring-green-dark);
}

.progress-track {
  margin-top: 10px;
  height: 8px;
  border-radius: 999px;
  overflow: hidden;
  background: var(--spring-progress-track);
}

.progress-fill {
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, var(--spring-green) 0%, var(--spring-green-dark) 100%);
  transition: width 0.2s ease;
}

.upload-progress-meta {
  margin: 8px 0 0;
  display: flex;
  justify-content: space-between;
  gap: 12px;
  font-size: 0.8rem;
  color: var(--spring-muted);
}

.upload-file-name {
  word-break: break-all;
}

.paste-toggle {
  width: 100%;
  justify-content: flex-start;
}

.paste-form {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px;
  border: 1px dashed var(--spring-border);
  border-radius: 8px;
  background: var(--spring-soft-bg);
}

.paste-hint {
  margin: 0;
  font-size: 0.82rem;
  color: var(--spring-muted);
  line-height: 1.45;
}

.paste-form textarea {
  width: 100%;
  min-height: 160px;
  resize: vertical;
  border: 1px solid var(--spring-border);
  border-radius: 8px;
  padding: 10px;
  font: inherit;
  background: var(--spring-elevated-bg);
  color: var(--spring-text);
}

.paste-form input,
.paste-form textarea {
  box-sizing: border-box;
}

.action-message {
  margin: 0 0 10px;
  color: var(--spring-green-dark);
  font-size: 0.9rem;
}

.import-progress {
  margin-bottom: 12px;
  padding: 12px;
  border: 1px solid var(--spring-border);
  border-radius: 8px;
  background: var(--spring-soft-bg-2);
}

.import-progress-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 0.92rem;
}

.import-spinner {
  width: 14px;
  height: 14px;
  border: 2px solid #d7e6d1;
  border-top-color: var(--spring-green-dark);
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

.import-progress-url {
  margin: 8px 0 0;
  font-size: 0.8rem;
  color: var(--spring-muted);
  word-break: break-all;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.error {
  margin: 0 0 10px;
  color: var(--spring-danger);
  font-size: 0.9rem;
}

.state {
  padding: 24px 12px;
  text-align: center;
  color: var(--spring-muted);
}

.state.empty {
  border: 1px dashed var(--spring-border);
  border-radius: 8px;
  background: var(--spring-soft-bg);
}

.document-list {
  list-style: none;
  margin: 0;
  padding: 0;
  overflow: auto;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.document-item {
  padding: 12px;
  border: 1px solid var(--spring-border);
  border-radius: 8px;
  background: var(--spring-soft-bg);
  cursor: pointer;
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}

.document-item:hover,
.document-item.active {
  border-color: var(--spring-green);
  box-shadow: 0 4px 12px rgba(109, 179, 63, 0.12);
}

.document-item.active {
  background: var(--spring-green-light);
}

.doc-top {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  align-items: center;
}

.doc-top strong {
  font-size: 0.95rem;
  word-break: break-word;
}

.badge {
  font-size: 0.72rem;
  padding: 2px 8px;
  border-radius: 999px;
  text-transform: uppercase;
  background: var(--spring-badge-bg);
  color: var(--spring-muted);
  flex-shrink: 0;
}

.badge.indexed {
  background: var(--spring-green-light);
  color: var(--spring-green-dark);
}

.badge.failed {
  background: var(--spring-danger-hover-bg);
  color: var(--spring-danger);
}

.badge.indexing,
.badge.pending {
  background: var(--spring-info-bg);
  color: var(--spring-info);
}

.doc-meta {
  margin-top: 6px;
  color: var(--spring-muted);
  font-size: 0.82rem;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

.topic-badge {
  background: var(--spring-green-light);
  color: var(--spring-green-dark);
  border-radius: 999px;
  padding: 2px 8px;
  font-weight: 600;
}

.doc-url,
.doc-error {
  margin: 6px 0 0;
  font-size: 0.78rem;
  word-break: break-all;
}

.doc-url {
  color: var(--spring-muted);
}

.doc-error {
  color: var(--spring-danger);
}

.doc-actions {
  display: flex;
  gap: 8px;
  margin-top: 10px;
}

@media (max-width: 900px) {
  .crawl-form {
    grid-template-columns: 1fr 1fr;
  }
}
</style>
