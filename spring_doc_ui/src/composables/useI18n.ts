import { translate, type MessageKey } from '../i18n/messages'
import { useSettings } from './useSettings'

export function useI18n() {
  const { locale } = useSettings()

  function t(key: MessageKey, params?: Record<string, string | number>) {
    return translate(locale.value, key, params)
  }

  return { t, locale }
}
