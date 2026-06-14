<template>
  <main class="page-shell documents-page">
    <h2 class="page-title">{{ t('documents.title') }}</h2>
    <p class="page-subtitle">{{ t('documents.subtitle') }}</p>

    <TopicSelector @changed="handleTopicChanged" />

    <DocumentPanel
      :selected-id="selectedDocumentId"
      @select="selectedDocumentId = $event"
      @ask="goToChat"
    />
  </main>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import DocumentPanel from '../components/DocumentPanel.vue'
import TopicSelector from '../components/TopicSelector.vue'
import { useI18n } from '../composables/useI18n'
import { useTopics } from '../composables/useTopics'

const { t } = useI18n()
const router = useRouter()
const { selectedTopicId } = useTopics()
const selectedDocumentId = ref<string | null>(null)

function goToChat(documentId: string) {
  router.push({
    name: 'chat',
    query: {
      topicId: selectedTopicId.value || undefined,
      documentId
    }
  })
}

function handleTopicChanged() {
  selectedDocumentId.value = null
}
</script>

<style scoped>
.documents-page :deep(.documents-panel) {
  padding: 20px;
}
</style>
