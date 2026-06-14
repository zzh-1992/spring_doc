import { ref, watch } from 'vue'
import { listTopics } from '../api'
import { translate } from '../i18n/messages'
import type { Topic } from '../types'
import { useSettings } from './useSettings'

const STORAGE_KEY = 'spring-doc-selected-topic-id'

const topics = ref<Topic[]>([])
const selectedTopicId = ref<string | null>(localStorage.getItem(STORAGE_KEY))
const loading = ref(false)
const error = ref('')

watch(selectedTopicId, (value) => {
  if (value) {
    localStorage.setItem(STORAGE_KEY, value)
  } else {
    localStorage.removeItem(STORAGE_KEY)
  }
})

async function loadTopics() {
  loading.value = true
  error.value = ''
  try {
    topics.value = await listTopics()
    if (!selectedTopicId.value && topics.value.length > 0) {
      selectedTopicId.value = topics.value[0].id
    }
    if (selectedTopicId.value && !topics.value.some((topic) => topic.id === selectedTopicId.value)) {
      selectedTopicId.value = topics.value[0]?.id ?? null
    }
  } catch (e) {
    const { locale } = useSettings()
    error.value = e instanceof Error ? e.message : translate(locale.value, 'error.loadTopics')
  } finally {
    loading.value = false
  }
}

function selectTopic(topicId: string | null) {
  selectedTopicId.value = topicId
}

function selectedTopic() {
  return topics.value.find((topic) => topic.id === selectedTopicId.value) ?? null
}

export function useTopics() {
  return {
    topics,
    selectedTopicId,
    loading,
    error,
    loadTopics,
    selectTopic,
    selectedTopic
  }
}
