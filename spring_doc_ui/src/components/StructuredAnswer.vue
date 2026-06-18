<template>
  <div v-if="structured" class="structured-answer">
    <p class="structured-label">{{ label }}</p>

    <table v-if="isPersonaList" class="structured-table">
      <thead>
        <tr>
          <th>{{ t('structured.personaName') }}</th>
          <th>{{ t('structured.personaType') }}</th>
          <th>{{ t('structured.personaOwner') }}</th>
          <th>{{ t('structured.description') }}</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="row in personaRows" :key="row.name">
          <td>{{ row.name }}</td>
          <td>{{ row.type }}</td>
          <td>{{ row.owner }}</td>
          <td>{{ row.description }}</td>
        </tr>
      </tbody>
    </table>

    <table v-else-if="isUserList" class="structured-table">
      <thead>
        <tr>
          <th>{{ t('structured.username') }}</th>
          <th>{{ t('structured.displayName') }}</th>
          <th>{{ t('structured.department') }}</th>
          <th>{{ t('structured.personas') }}</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="row in userRows" :key="row.username">
          <td>{{ row.username }}</td>
          <td>{{ row.displayName }}</td>
          <td>{{ row.department }}</td>
          <td>{{ row.personas.join(', ') }}</td>
        </tr>
      </tbody>
    </table>

    <table v-else-if="isBucketList" class="structured-table">
      <thead>
        <tr>
          <th>{{ t('structured.bucketName') }}</th>
          <th>{{ t('structured.market') }}</th>
          <th>{{ t('structured.cluster') }}</th>
          <th>{{ t('structured.env') }}</th>
          <th>{{ t('structured.personas') }}</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="row in bucketRows" :key="row.name">
          <td>{{ row.name }}</td>
          <td>{{ row.market }}</td>
          <td>{{ row.cluster }}</td>
          <td>{{ row.env }}</td>
          <td>{{ row.personas.join(', ') }}</td>
        </tr>
      </tbody>
    </table>

    <dl v-else-if="isDetail" class="structured-detail">
      <template v-for="(value, key) in detailEntries" :key="key">
        <dt>{{ key }}</dt>
        <dd>{{ formatValue(value) }}</dd>
      </template>
    </dl>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from '../composables/useI18n'
import type { StructuredPayload } from '../types'

const props = defineProps<{
  structured?: StructuredPayload | null
}>()

const { t } = useI18n()

const label = computed(() => {
  if (!props.structured) return ''
  if (props.structured.type.endsWith('_list') || props.structured.type.endsWith('_detail') || props.structured.type.endsWith('_owner')) {
    return t('chat.toolDataSource')
  }
  return ''
})

const isPersonaList = computed(() => props.structured?.type === 'persona_list')
const isUserList = computed(() => props.structured?.type === 'user_list')
const isBucketList = computed(() => props.structured?.type === 'bucket_list')
const isDetail = computed(() =>
  props.structured?.type === 'persona_detail'
  || props.structured?.type === 'user_detail'
  || props.structured?.type === 'bucket_detail'
  || props.structured?.type === 'persona_owner'
)

interface PersonaRow {
  name: string
  type: string
  owner: string
  description: string
}

interface UserRow {
  username: string
  displayName: string
  department: string
  personas: string[]
}

interface BucketRow {
  name: string
  market: string
  cluster: string
  env: string
  personas: string[]
}

const personaRows = computed(() => normalizeArray<PersonaRow>(props.structured?.data))
const userRows = computed(() => normalizeArray<UserRow>(props.structured?.data))
const bucketRows = computed(() =>
  normalizeArray<Record<string, unknown>>(props.structured?.data).map((row) => ({
    name: String(row.name ?? ''),
    market: String(row.market ?? ''),
    cluster: String(row.cluster ?? ''),
    env: String(row.env ?? ''),
    personas: normalizeStringArray(row.personas)
  }))
)

const detailEntries = computed(() => {
  if (!props.structured?.data || Array.isArray(props.structured.data)) {
    return {}
  }
  return props.structured.data as Record<string, unknown>
})

function normalizeArray<T>(value: unknown): T[] {
  return Array.isArray(value) ? value as T[] : []
}

function normalizeStringArray(value: unknown): string[] {
  if (Array.isArray(value)) {
    return value.map((item) => String(item))
  }
  return []
}

function formatValue(value: unknown) {
  if (Array.isArray(value)) {
    return value.join(', ')
  }
  if (value == null) {
    return '-'
  }
  return String(value)
}
</script>

<style scoped>
.structured-answer {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px dashed var(--spring-border);
}

.structured-label {
  margin: 0 0 8px;
  font-size: 0.82rem;
  color: var(--spring-green-dark);
  font-weight: 600;
}

.structured-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 0.82rem;
}

.structured-table th,
.structured-table td {
  border: 1px solid var(--spring-border);
  padding: 6px 8px;
  text-align: left;
  vertical-align: top;
}

.structured-table th {
  background: var(--spring-soft-bg-2);
}

.structured-detail {
  display: grid;
  grid-template-columns: 120px 1fr;
  gap: 6px 10px;
  margin: 0;
  font-size: 0.82rem;
}

.structured-detail dt {
  margin: 0;
  color: var(--spring-muted);
  font-weight: 600;
}

.structured-detail dd {
  margin: 0;
  word-break: break-word;
}
</style>
