<template>
  <div class="settings-bar">
    <div class="settings-section" role="group" :aria-label="t('settings.theme')">
      <button
        class="settings-chip"
        :class="{ active: theme === 'light' }"
        type="button"
        :title="t('settings.themeLight')"
        :aria-label="t('settings.themeLight')"
        :aria-pressed="theme === 'light'"
        @click="setTheme('light')"
      >
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <circle cx="12" cy="12" r="4.5" fill="none" stroke="currentColor" stroke-width="1.8" />
          <path
            d="M12 2.5v2.2M12 19.3v2.2M4.6 4.6l1.6 1.6M17.8 17.8l1.6 1.6M2.5 12h2.2M19.3 12h2.2M4.6 19.4l1.6-1.6M17.8 6.2l1.6-1.6"
            fill="none"
            stroke="currentColor"
            stroke-width="1.8"
            stroke-linecap="round"
          />
        </svg>
      </button>
      <button
        class="settings-chip"
        :class="{ active: theme === 'dark' }"
        type="button"
        :title="t('settings.themeDark')"
        :aria-label="t('settings.themeDark')"
        :aria-pressed="theme === 'dark'"
        @click="setTheme('dark')"
      >
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path
            d="M20 14.5A7.5 7.5 0 0 1 9.5 4 6.5 6.5 0 1 0 20 14.5Z"
            fill="none"
            stroke="currentColor"
            stroke-width="1.8"
            stroke-linejoin="round"
          />
        </svg>
      </button>
    </div>

    <span class="settings-divider" aria-hidden="true" />

    <div class="settings-section" role="group" :aria-label="t('settings.language')">
      <button
        class="settings-chip text-chip"
        :class="{ active: locale === 'zh' }"
        type="button"
        :title="t('settings.langZh')"
        :aria-label="t('settings.langZh')"
        :aria-pressed="locale === 'zh'"
        @click="setLocale('zh')"
      >
        中
      </button>
      <button
        class="settings-chip text-chip"
        :class="{ active: locale === 'en' }"
        type="button"
        :title="t('settings.langEn')"
        :aria-label="t('settings.langEn')"
        :aria-pressed="locale === 'en'"
        @click="setLocale('en')"
      >
        EN
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useI18n } from '../composables/useI18n'
import { useSettings } from '../composables/useSettings'

const { t } = useI18n()
const { theme, locale, setTheme, setLocale } = useSettings()
</script>

<style scoped>
.settings-bar {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  width: 10.25rem;
  min-width: 10.25rem;
  max-width: 10.25rem;
  padding: 4px;
  border-radius: 999px;
  border: 1px solid var(--spring-border);
  background: var(--spring-soft-bg);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.04);
  flex-shrink: 0;
}

.settings-section {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.settings-divider {
  width: 1px;
  height: 22px;
  background: var(--spring-border);
  flex-shrink: 0;
}

.settings-chip {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 2rem;
  height: 2rem;
  border: none;
  border-radius: 999px;
  background: transparent;
  color: var(--spring-muted);
  cursor: pointer;
  transition: background 0.15s ease, color 0.15s ease, box-shadow 0.15s ease;
}

.settings-chip svg {
  width: 1rem;
  height: 1rem;
}

.settings-chip.text-chip {
  width: 2.125rem;
  font-size: 0.72rem;
  font-weight: 700;
  letter-spacing: 0.02em;
}

.settings-chip:hover {
  color: var(--spring-text);
  background: var(--spring-elevated-bg);
}

.settings-chip.active {
  color: #fff;
  background: var(--spring-green);
  box-shadow: 0 2px 8px rgba(109, 179, 63, 0.28);
}

.settings-chip.active:hover {
  background: var(--spring-green-dark);
  color: #fff;
}
</style>
