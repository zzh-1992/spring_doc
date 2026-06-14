<template>
  <section class="topic-bar panel">
    <div class="topic-header">
      <div>
        <h3>{{ t('topics.title') }}</h3>
        <p>{{ t('topics.subtitle') }}</p>
      </div>
      <button class="btn ghost tiny" :disabled="loading" @click="loadTopics">{{ t('topics.refresh') }}</button>
    </div>

    <div class="topic-tabs">
      <button
        v-for="topic in topics"
        :key="topic.id"
        class="topic-tab"
        :class="{ active: topic.id === selectedTopicId }"
        @click="selectTopic(topic.id)"
      >
        <span class="topic-name">{{ topic.name }}</span>
        <span class="topic-count">{{ topic.documentCount }}</span>
      </button>
    </div>

    <form class="create-topic" @submit.prevent="handleCreateTopic">
      <input v-model="newTopicName" type="text" :placeholder="t('topics.newPlaceholder')" maxlength="100" />
      <input v-model="newTopicDescription" type="text" :placeholder="t('topics.descPlaceholder')" maxlength="500" />
      <button class="btn secondary tiny" type="submit" :disabled="creating || !newTopicName.trim()">
        {{ t('topics.add') }}
      </button>
    </form>

    <p v-if="error" class="error">{{ error }}</p>
  </section>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { createTopic } from '../api'
import { useI18n } from '../composables/useI18n'
import { useTopics } from '../composables/useTopics'

const { t } = useI18n()

const emit = defineEmits<{
  changed: []
}>()

const { topics, selectedTopicId, loading, error, loadTopics, selectTopic } = useTopics()
const newTopicName = ref('')
const newTopicDescription = ref('')
const creating = ref(false)

async function handleCreateTopic() {
  creating.value = true
  error.value = ''
  try {
    const topic = await createTopic(newTopicName.value.trim(), newTopicDescription.value.trim() || undefined)
    newTopicName.value = ''
    newTopicDescription.value = ''
    await loadTopics()
    selectTopic(topic.id)
    emit('changed')
  } catch (e) {
    error.value = e instanceof Error ? e.message : t('error.createTopic')
  } finally {
    creating.value = false
  }
}

onMounted(async () => {
  await loadTopics()
  emit('changed')
})

defineExpose({ loadTopics, selectedTopicId })
</script>

<style scoped>
.topic-bar {
  padding: 16px 20px;
  margin-bottom: 18px;
}

.topic-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 12px;
}

.topic-header h3 {
  margin: 0;
  font-size: 1rem;
  color: var(--spring-text);
}

.topic-header p {
  margin: 4px 0 0;
  color: var(--spring-muted);
  font-size: 0.85rem;
}

.topic-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 12px;
}

.topic-tab {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  border: 1px solid var(--spring-border);
  background: var(--spring-input-bg);
  color: var(--spring-text);
  border-radius: 999px;
  padding: 8px 14px;
  font-weight: 600;
}

.topic-tab.active {
  background: var(--spring-green-light);
  border-color: var(--spring-green);
  color: var(--spring-green-dark);
}

.topic-count {
  min-width: 22px;
  text-align: center;
  border-radius: 999px;
  background: rgba(109, 179, 63, 0.15);
  color: var(--spring-green-dark);
  font-size: 0.78rem;
  padding: 2px 8px;
}

.create-topic {
  display: grid;
  grid-template-columns: 1fr 1.2fr auto;
  gap: 8px;
}

.error {
  margin: 10px 0 0;
  color: var(--spring-danger);
  font-size: 0.85rem;
}

@media (max-width: 768px) {
  .create-topic {
    grid-template-columns: 1fr;
  }
}
</style>
