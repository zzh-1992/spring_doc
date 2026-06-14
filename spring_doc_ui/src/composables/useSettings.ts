import { ref, watch } from 'vue'
import type { Locale, Theme } from '../i18n/messages'

const THEME_KEY = 'spring-doc-theme'
const LOCALE_KEY = 'spring-doc-locale'

const theme = ref<Theme>(readTheme())
const locale = ref<Locale>(readLocale())

function readTheme(): Theme {
  const stored = localStorage.getItem(THEME_KEY)
  return stored === 'dark' ? 'dark' : 'light'
}

function readLocale(): Locale {
  const stored = localStorage.getItem(LOCALE_KEY)
  return stored === 'en' ? 'en' : 'zh'
}

export function applyTheme(value: Theme) {
  document.documentElement.setAttribute('data-theme', value)
}

export function initSettings() {
  applyTheme(theme.value)
  document.documentElement.setAttribute('lang', locale.value === 'zh' ? 'zh-CN' : 'en')
}

watch(theme, (value) => {
  localStorage.setItem(THEME_KEY, value)
  applyTheme(value)
})

watch(locale, (value) => {
  localStorage.setItem(LOCALE_KEY, value)
  document.documentElement.setAttribute('lang', value === 'zh' ? 'zh-CN' : 'en')
})

export function useSettings() {
  function setTheme(value: Theme) {
    theme.value = value
  }

  function setLocale(value: Locale) {
    locale.value = value
  }

  return {
    theme,
    locale,
    setTheme,
    setLocale
  }
}
