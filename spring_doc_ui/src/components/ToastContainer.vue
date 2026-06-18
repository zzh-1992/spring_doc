<template>
  <Teleport to="body">
    <div class="toast-stack" aria-live="polite" aria-atomic="false">
      <TransitionGroup name="toast">
        <div
          v-for="toast in toasts"
          :key="toast.id"
          class="toast"
          :class="toast.type"
          role="status"
        >
          <span class="toast-icon" aria-hidden="true">{{ iconFor(toast.type) }}</span>
          <p class="toast-message">{{ toast.message }}</p>
          <button
            type="button"
            class="toast-close"
            :aria-label="t('toast.close')"
            @click="dismissToast(toast.id)"
          >
            ×
          </button>
        </div>
      </TransitionGroup>
    </div>
  </Teleport>
</template>

<script setup lang="ts">
import { useI18n } from '../composables/useI18n'
import { useToast, type ToastType } from '../composables/useToast'

const { t } = useI18n()
const { toasts, dismissToast } = useToast()

function iconFor(type: ToastType) {
  if (type === 'success') return '✓'
  if (type === 'error') return '!'
  return 'i'
}
</script>

<style scoped>
.toast-stack {
  position: fixed;
  top: 20px;
  right: 20px;
  z-index: 9999;
  display: flex;
  flex-direction: column;
  gap: 10px;
  width: min(360px, calc(100vw - 32px));
  pointer-events: none;
}

.toast {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 12px 14px;
  border-radius: 10px;
  border: 1px solid var(--spring-border);
  background: var(--spring-surface);
  box-shadow: var(--spring-shadow);
  pointer-events: auto;
}

.toast.success {
  border-color: var(--spring-status-online-border);
  background: var(--spring-green-light);
}

.toast.error {
  border-color: var(--spring-status-offline-border);
  background: var(--spring-danger-hover-bg);
}

.toast-icon {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 0.85rem;
  font-weight: 700;
  flex-shrink: 0;
}

.toast.success .toast-icon {
  background: var(--spring-green);
  color: #fff;
}

.toast.error .toast-icon {
  background: var(--spring-danger);
  color: #fff;
}

.toast.info .toast-icon {
  background: var(--spring-info-bg);
  color: var(--spring-info);
}

.toast-message {
  margin: 0;
  flex: 1;
  font-size: 0.92rem;
  line-height: 1.45;
  color: var(--spring-text);
  word-break: break-word;
}

.toast-close {
  border: none;
  background: transparent;
  color: var(--spring-muted);
  font-size: 1.1rem;
  line-height: 1;
  padding: 0;
  cursor: pointer;
  flex-shrink: 0;
}

.toast-close:hover {
  color: var(--spring-text);
}

.toast-enter-active,
.toast-leave-active {
  transition: opacity 0.25s ease, transform 0.25s ease;
}

.toast-enter-from,
.toast-leave-to {
  opacity: 0;
  transform: translateX(16px);
}

@media (max-width: 600px) {
  .toast-stack {
    top: auto;
    bottom: 16px;
    right: 16px;
    left: 16px;
    width: auto;
  }
}
</style>
