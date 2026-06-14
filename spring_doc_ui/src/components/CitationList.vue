<template>
  <div class="citations">
    <h4>{{ t('chat.citations') }}</h4>

    <section
      v-for="group in visibleGroups"
      :key="'visible-' + group.source"
      class="citation-group"
    >
      <header class="citation-group-header">
        <component :is="sourceTag(group.items[0]?.source ?? group.source)" v-bind="sourceAttrs(group.items[0]?.source ?? group.source)" class="citation-group-title">
          {{ sourcePathLabel(group.items[0]?.source ?? group.source) }}
        </component>
        <span v-if="group.items.length > 1" class="citation-group-count">
          {{ t('chat.citationsInDoc', { count: group.items.length }) }}
        </span>
      </header>
      <div
        v-for="(item, index) in group.items"
        :key="group.source + '-visible-' + index"
        class="citation citation-nested"
      >
        <p>{{ item.excerpt }}</p>
      </div>
    </section>

    <div v-if="hasHidden" class="citations-more">
      <button type="button" class="citations-toggle" @click="expanded = !expanded">
        {{ expanded ? t('chat.citationsCollapse') : expandLabel }}
      </button>

      <div v-if="expanded" class="citations-grouped">
        <section
          v-for="group in hiddenGroups"
          :key="'hidden-' + group.source"
          class="citation-group"
        >
          <header class="citation-group-header">
            <component :is="sourceTag(group.items[0]?.source ?? group.source)" v-bind="sourceAttrs(group.items[0]?.source ?? group.source)" class="citation-group-title">
              {{ sourcePathLabel(group.items[0]?.source ?? group.source) }}
            </component>
            <span class="citation-group-count">
              {{ t('chat.citationsInDoc', { count: group.items.length }) }}
            </span>
          </header>
          <div
            v-for="(item, index) in group.items"
            :key="group.source + '-hidden-' + index"
            class="citation citation-nested"
          >
            <p>{{ item.excerpt }}</p>
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useI18n } from '../composables/useI18n'
import type { Citation } from '../types'
import {
  isSourceUrl,
  sourcePathLabel,
  splitCitations
} from '../utils/citations'

const VISIBLE_COUNT = 6

const props = defineProps<{
  citations: Citation[]
}>()

const { t } = useI18n()
const expanded = ref(false)

const split = computed(() => splitCitations(props.citations, VISIBLE_COUNT))
const visibleGroups = computed(() => split.value.visibleGroups)
const hiddenGroups = computed(() => split.value.hiddenGroups)
const hasHidden = computed(() => split.value.hiddenCount > 0)

const expandLabel = computed(() =>
  t('chat.citationsExpand', {
    count: split.value.hiddenCount,
    docs: split.value.hiddenDocCount
  })
)

watch(
  () => props.citations,
  () => {
    expanded.value = false
  }
)

function sourceTag(source: string) {
  return isSourceUrl(source) ? 'a' : 'span'
}

function sourceAttrs(source: string) {
  if (!isSourceUrl(source)) {
    return {}
  }
  return {
    href: source,
    target: '_blank',
    rel: 'noreferrer',
    title: source
  }
}
</script>

<style scoped>
.citations {
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px solid var(--spring-border);
}

.citations h4 {
  margin: 0 0 10px;
  font-size: 0.82rem;
  color: var(--spring-muted);
}

.citation-group {
  border: 1px solid var(--spring-border);
  border-radius: 8px;
  background: var(--spring-soft-bg);
  overflow: hidden;
  margin-bottom: 8px;
}

.citation-group:last-child {
  margin-bottom: 0;
}

.citation-group-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  padding: 8px 10px;
  background: var(--spring-soft-bg-2);
  border-bottom: 1px solid var(--spring-border);
}

.citation-group-title {
  color: var(--spring-green-dark);
  font-weight: 600;
  font-size: 0.82rem;
  word-break: break-all;
  text-decoration: none;
}

.citation-group-title:hover {
  text-decoration: underline;
}

.citation-group-count {
  flex-shrink: 0;
  font-size: 0.72rem;
  color: var(--spring-muted);
  background: var(--spring-elevated-bg);
  border: 1px solid var(--spring-border);
  border-radius: 999px;
  padding: 2px 8px;
}

.citation-nested {
  margin: 0;
  padding: 8px 10px;
  border-bottom: 1px solid var(--spring-border);
  font-size: 0.82rem;
}

.citation-nested:last-child {
  border-bottom: none;
}

.citation-nested p {
  margin: 0;
  color: var(--spring-muted);
  line-height: 1.45;
}

.citations-more {
  margin-top: 8px;
}

.citations-toggle {
  border: 1px dashed var(--spring-border);
  background: var(--spring-soft-bg);
  color: var(--spring-muted);
  border-radius: 8px;
  padding: 6px 10px;
  font-size: 0.78rem;
  cursor: pointer;
  width: 100%;
  text-align: left;
}

.citations-toggle:hover {
  border-color: var(--spring-green);
  color: var(--spring-green-dark);
  background: var(--spring-green-light);
}

.citations-grouped {
  margin-top: 10px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
</style>
