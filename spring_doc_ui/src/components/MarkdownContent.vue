<template>
  <div class="markdown-body" v-html="html" />
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { renderMarkdown } from '../utils/renderMarkdown'

const props = defineProps<{
  content: string
}>()

const html = computed(() => renderMarkdown(props.content))
</script>

<style scoped>
.markdown-body {
  font-size: 0.95rem;
  line-height: 1.6;
  color: var(--spring-text);
  word-break: break-word;
}

.markdown-body :deep(p),
.markdown-body :deep(ul),
.markdown-body :deep(ol),
.markdown-body :deep(blockquote),
.markdown-body :deep(pre) {
  margin: 0 0 0.75em;
}

.markdown-body :deep(p:last-child),
.markdown-body :deep(ul:last-child),
.markdown-body :deep(ol:last-child),
.markdown-body :deep(blockquote:last-child),
.markdown-body :deep(pre:last-child) {
  margin-bottom: 0;
}

.markdown-body :deep(h1),
.markdown-body :deep(h2),
.markdown-body :deep(h3),
.markdown-body :deep(h4) {
  margin: 0.9em 0 0.45em;
  line-height: 1.35;
  color: var(--spring-text);
}

.markdown-body :deep(h1) {
  font-size: 1.25rem;
}

.markdown-body :deep(h2) {
  font-size: 1.12rem;
}

.markdown-body :deep(h3),
.markdown-body :deep(h4) {
  font-size: 1rem;
}

.markdown-body :deep(ul),
.markdown-body :deep(ol) {
  padding-left: 1.35em;
}

.markdown-body :deep(li + li) {
  margin-top: 0.25em;
}

.markdown-body :deep(a) {
  color: var(--spring-green-dark);
  text-decoration: underline;
  text-underline-offset: 2px;
}

.markdown-body :deep(a:hover) {
  color: var(--spring-green);
}

.markdown-body :deep(code) {
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 0.88em;
  padding: 0.12em 0.35em;
  border-radius: 4px;
  background: var(--spring-soft-bg-2);
  border: 1px solid var(--spring-border);
}

.markdown-body :deep(pre) {
  padding: 10px 12px;
  border-radius: 8px;
  overflow-x: auto;
  background: var(--spring-soft-bg-2);
  border: 1px solid var(--spring-border);
}

.markdown-body :deep(pre code) {
  padding: 0;
  border: none;
  background: transparent;
  font-size: 0.85em;
}

.markdown-body :deep(blockquote) {
  padding: 0.2em 0.85em;
  border-left: 3px solid var(--spring-green);
  color: var(--spring-muted);
  background: var(--spring-soft-bg);
  border-radius: 0 6px 6px 0;
}

.markdown-body :deep(table) {
  width: 100%;
  border-collapse: collapse;
  margin: 0.5em 0 0.75em;
  font-size: 0.9em;
}

.markdown-body :deep(th),
.markdown-body :deep(td) {
  border: 1px solid var(--spring-border);
  padding: 6px 8px;
  text-align: left;
}

.markdown-body :deep(th) {
  background: var(--spring-soft-bg);
}

.markdown-body :deep(hr) {
  border: none;
  border-top: 1px solid var(--spring-border);
  margin: 0.85em 0;
}
</style>
