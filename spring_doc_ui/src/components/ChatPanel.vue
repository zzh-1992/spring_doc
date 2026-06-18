<template>
  <section class="panel chat-panel">
    <header class="panel-header">
      <div class="header-actions">
        <span v-if="currentTopicName" class="topic-chip">{{ currentTopicName }}</span>
        <select v-model="scope">
          <option value="all">{{ t('chat.scopeAll') }}</option>
          <option v-for="doc in documents" :key="doc.id" :value="doc.id">
            {{ doc.title }}
          </option>
        </select>
        <button class="btn ghost" @click="startNewSession">{{ t('chat.newSession') }}</button>
      </div>
    </header>

    <div ref="messagesRef" class="messages">
      <div v-if="messages.length === 0" class="welcome">
        <h3>{{ t('chat.welcome') }}</h3>
        <p>{{ t('chat.currentTopic', { topic: currentTopicName || t('chat.noTopic') }) }}</p>
        <div class="suggestions">
          <button
            v-for="item in suggestions"
            :key="item"
            class="suggestion"
            @click="useSuggestion(item)"
          >
            {{ item }}
          </button>
        </div>
      </div>

      <article
        v-for="message in messages"
        :key="message.id"
        class="message"
        :class="message.role"
      >
        <div class="bubble">
          <p v-if="message.role === 'user'" class="plain-text">{{ message.content }}</p>
          <MarkdownContent v-else-if="message.content" :content="message.content" />
          <div v-if="message.pending" class="typing">{{ t('chat.thinking') }}</div>
          <StructuredAnswer v-if="message.structured" :structured="message.structured" />
          <p v-if="message.toolCalls?.length" class="tool-call-hint">
            {{ t('chat.toolsUsed', { tools: message.toolCalls.map((item) => item.name).join(', ') }) }}
          </p>
          <CitationList v-if="message.citations?.length" :citations="message.citations" />
        </div>
      </article>
    </div>

    <form class="composer" @submit.prevent="sendMessage">
      <textarea
        v-model="draft"
        rows="3"
        :placeholder="t('chat.placeholder')"
        :disabled="sending"
        @keydown.enter.exact.prevent="sendMessage"
      />
      <div class="composer-actions">
        <span v-if="error" class="error">{{ error }}</span>
        <button class="btn" type="submit" :disabled="sending || !draft.trim()">
          {{ sending ? t('chat.sending') : t('chat.send') }}
        </button>
      </div>
    </form>
  </section>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { askQuestion, createSession, listDocuments } from '../api'
import MarkdownContent from './MarkdownContent.vue'
import CitationList from './CitationList.vue'
import StructuredAnswer from './StructuredAnswer.vue'
import { useI18n } from '../composables/useI18n'
import { useTopics } from '../composables/useTopics'
import type { DocumentItem, UiMessage } from '../types'

const props = defineProps<{
  initialTopicId?: string | null
  initialDocumentId?: string | null
}>()

const { t } = useI18n()
const { selectedTopicId, selectTopic, selectedTopic } = useTopics()

const messages = ref<UiMessage[]>([])
const documents = ref<DocumentItem[]>([])
const draft = ref('')
const sending = ref(false)
const error = ref('')
const sessionId = ref<string | null>(null)
const scope = ref<string>('all')
const messagesRef = ref<HTMLElement | null>(null)

const currentTopicName = computed(() => selectedTopic()?.name ?? '')

const suggestions = computed(() => {
  const topic = selectedTopic()?.name
  if (topic === 'Trino') {
    return [
      t('suggestion.trino.1'),
      t('suggestion.trino.2'),
      t('suggestion.trino.3')
    ]
  }
  if (topic === 'Spring') {
    return [
      t('suggestion.spring.1'),
      t('suggestion.spring.2'),
      t('suggestion.spring.3')
    ]
  }
  if (topic === 'RBAC') {
    return [
      t('suggestion.rbac.1'),
      t('suggestion.rbac.2'),
      t('suggestion.rbac.3')
    ]
  }
  return []
})

watch(
  () => props.initialTopicId,
  (id) => {
    if (id) {
      selectTopic(id)
    }
  },
  { immediate: true }
)

watch(
  () => props.initialDocumentId,
  (id) => {
    if (id) {
      scope.value = id
    }
  },
  { immediate: true }
)

watch(selectedTopicId, async () => {
  scope.value = 'all'
  await loadDocuments()
})

async function loadDocuments() {
  try {
    documents.value = await listDocuments(selectedTopicId.value)
  } catch {
    documents.value = []
  }
}

async function ensureSession() {
  if (sessionId.value) return
  const session = await createSession(`${currentTopicName.value || 'Document AI'} Chat`)
  sessionId.value = session.id
}

async function sendMessage() {
  const question = draft.value.trim()
  if (!question || sending.value) return

  sending.value = true
  error.value = ''
  draft.value = ''

  const userMessage: UiMessage = {
    id: crypto.randomUUID(),
    role: 'user',
    content: question
  }
  const pendingMessage: UiMessage = {
    id: crypto.randomUUID(),
    role: 'assistant',
    content: '',
    pending: true
  }

  messages.value.push(userMessage, pendingMessage)
  await scrollToBottom()

  try {
    await ensureSession()
    const response = await askQuestion(
      question,
      selectedTopicId.value,
      sessionId.value,
      scope.value === 'all' ? null : scope.value
    )
    if (response.sessionId) {
      sessionId.value = response.sessionId
    }

    const index = messages.value.findIndex((item) => item.id === pendingMessage.id)
    if (index >= 0) {
      messages.value[index] = {
        id: pendingMessage.id,
        role: 'assistant',
        content: response.answer,
        citations: response.citations,
        mode: response.mode,
        toolCalls: response.toolCalls,
        structured: response.structured
      }
    }
  } catch (e) {
    messages.value = messages.value.filter((item) => item.id !== pendingMessage.id)
    error.value = e instanceof Error ? e.message : t('error.send')
    draft.value = question
  } finally {
    sending.value = false
    await scrollToBottom()
  }
}

function useSuggestion(text: string) {
  draft.value = text
  sendMessage()
}

async function startNewSession() {
  sessionId.value = null
  messages.value = []
  error.value = ''
  await ensureSession()
}

async function scrollToBottom() {
  await nextTick()
  if (messagesRef.value) {
    messagesRef.value.scrollTop = messagesRef.value.scrollHeight
  }
}

onMounted(async () => {
  await loadDocuments()
  try {
    await ensureSession()
  } catch (e) {
    error.value = e instanceof Error ? e.message : t('error.session')
  }
})
</script>

<style scoped>
.chat-panel {
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
  margin-bottom: 16px;
}

.panel-header h2 {
  margin: 0;
  font-size: 1.2rem;
}

.panel-header p {
  margin: 4px 0 0;
  color: var(--spring-muted);
  font-size: 0.9rem;
}

.header-actions {
  display: flex;
  gap: 8px;
  align-items: center;
}

.header-actions select {
  min-width: 220px;
  max-width: 320px;
}

.topic-chip {
  background: var(--spring-green-light);
  color: var(--spring-green-dark);
  border: 1px solid var(--spring-chip-border);
  border-radius: 999px;
  padding: 8px 12px;
  font-weight: 600;
  white-space: nowrap;
}

.messages {
  flex: 1;
  overflow: auto;
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  background: var(--spring-soft-bg);
  border: 1px solid var(--spring-border);
  border-radius: 8px;
}

.welcome {
  margin: auto;
  text-align: center;
  max-width: 520px;
  color: var(--spring-muted);
}

.welcome h3 {
  margin: 0 0 8px;
  color: var(--spring-text);
}

.suggestions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: center;
  margin-top: 16px;
}

.suggestion {
  border: 1px solid var(--spring-chip-border);
  background: var(--spring-green-light);
  color: var(--spring-green-dark);
  border-radius: 999px;
  padding: 8px 14px;
}

.message {
  display: flex;
}

.message.user {
  justify-content: flex-end;
}

.message.assistant {
  justify-content: flex-start;
}

.bubble {
  max-width: min(760px, 92%);
  padding: 12px 14px;
  border-radius: 12px;
  border: 1px solid var(--spring-border);
  background: var(--spring-elevated-bg);
}

.message.user .bubble {
  background: var(--spring-green-light);
  border-color: #b8ddb0;
}

.bubble .plain-text {
  margin: 0;
  white-space: pre-wrap;
}

.typing {
  margin-top: 8px;
  color: var(--spring-muted);
  font-size: 0.85rem;
}

.tool-call-hint {
  margin: 10px 0 0;
  font-size: 0.78rem;
  color: var(--spring-muted);
}

.composer {
  margin-top: 14px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.composer textarea {
  resize: vertical;
  min-height: 84px;
}

.composer-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.error {
  color: var(--spring-danger);
  font-size: 0.85rem;
}
</style>
