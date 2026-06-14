<template>
  <main class="page-shell chat-page">
    <h2 class="page-title">{{ t('chat.title') }}</h2>
    <p class="page-subtitle">{{ t('chat.subtitle') }}</p>

    <TopicSelector @changed="handleTopicChanged" />

    <ChatPanel
      :initial-topic-id="initialTopicId"
      :initial-document-id="initialDocumentId"
    />
  </main>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import ChatPanel from '../components/ChatPanel.vue'
import TopicSelector from '../components/TopicSelector.vue'
import { useI18n } from '../composables/useI18n'
import { useTopics } from '../composables/useTopics'

const { t } = useI18n()
const route = useRoute()
const { selectTopic } = useTopics()

const initialTopicId = computed(() => {
  const value = route.query.topicId
  return typeof value === 'string' ? value : null
})

const initialDocumentId = computed(() => {
  const value = route.query.documentId
  return typeof value === 'string' ? value : null
})

function handleTopicChanged() {
  // TopicSelector already updates shared selected topic state.
}

if (initialTopicId.value) {
  selectTopic(initialTopicId.value)
}
</script>

<style scoped>
.chat-page {
  display: flex;
  flex-direction: column;
  min-height: calc(100vh - 84px);
}

.chat-page :deep(.chat-panel) {
  flex: 1;
  min-height: 620px;
  padding: 20px;
  display: flex;
  flex-direction: column;
}
</style>
