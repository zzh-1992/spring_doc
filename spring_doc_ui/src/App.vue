<template>
  <div class="app">
    <header class="topbar">
      <div class="topbar-inner">
        <RouterLink to="/" class="brand">
          <span class="spring-leaf" aria-hidden="true"></span>
          <div>
            <h1>Spring Doc AI</h1>
            <p>{{ t('app.subtitle') }}</p>
          </div>
        </RouterLink>

        <nav class="nav">
          <RouterLink to="/" class="nav-link">{{ t('nav.documents') }}</RouterLink>
          <RouterLink to="/chat" class="nav-link">{{ t('nav.chat') }}</RouterLink>
        </nav>

        <div class="topbar-controls">
          <TopbarSettings />

          <div class="status" :class="{ online: backendOnline }">
            <span class="status-dot" aria-hidden="true" />
            <span class="status-text">
              {{ backendOnline ? t('status.backendOnline') : t('status.backendOffline') }}
            </span>
          </div>
        </div>
      </div>
    </header>

    <RouterView :key="locale" />
    <ToastContainer />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink, RouterView } from 'vue-router'
import ToastContainer from './components/ToastContainer.vue'
import TopbarSettings from './components/TopbarSettings.vue'
import { useI18n } from './composables/useI18n'

const { t, locale } = useI18n()
const backendOnline = ref(false)

async function checkHealth() {
  try {
    const response = await fetch('/actuator/health')
    backendOnline.value = response.ok
  } catch {
    backendOnline.value = false
  }
}

onMounted(checkHealth)
</script>

<style scoped>
.app {
  min-height: 100vh;
  background:
    linear-gradient(180deg, var(--spring-app-gradient-top) 0%, var(--spring-bg) 180px, var(--spring-bg) 100%);
}

.topbar {
  background: var(--spring-header-bg);
  border-bottom: 3px solid var(--spring-green);
  box-shadow: 0 2px 8px rgba(47, 51, 54, 0.06);
}

.topbar-inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 14px 24px;
  display: grid;
  grid-template-columns: 13.75rem minmax(0, 1fr) 17.75rem;
  align-items: center;
  gap: 16px;
}

.brand {
  display: flex;
  gap: 12px;
  align-items: center;
  text-decoration: none;
  color: inherit;
  width: 13.75rem;
  min-width: 13.75rem;
}

.spring-leaf {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background:
    radial-gradient(circle at 30% 30%, #8fd067 0%, var(--spring-green) 55%, var(--spring-green-dark) 100%);
  box-shadow: inset 0 -4px 8px rgba(0, 0, 0, 0.08);
  flex-shrink: 0;
}

.brand h1 {
  margin: 0;
  font-size: 1.15rem;
  color: var(--spring-green-dark);
  font-weight: 700;
}

.brand p {
  margin: 0;
  color: var(--spring-muted);
  font-size: 0.82rem;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 9.5rem;
}

.nav {
  display: flex;
  gap: 8px;
  justify-content: flex-start;
  min-width: 0;
}

.nav-link {
  text-decoration: none;
  color: var(--spring-text);
  padding: 8px 10px;
  border-radius: 6px;
  font-weight: 600;
  border: 1px solid transparent;
  transition: background 0.15s ease, color 0.15s ease, border-color 0.15s ease;
  width: 7rem;
  min-width: 7rem;
  max-width: 7rem;
  text-align: center;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.nav-link:hover {
  background: var(--spring-green-light);
  color: var(--spring-green-dark);
}

.nav-link.router-link-active {
  background: var(--spring-green);
  color: #fff;
}

.topbar-controls {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
  width: 17.75rem;
  min-width: 17.75rem;
  max-width: 17.75rem;
  flex-shrink: 0;
}

.status {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  width: 6.5rem;
  min-width: 6.5rem;
  max-width: 6.5rem;
  padding: 6px 8px;
  border-radius: 999px;
  font-size: 0.82rem;
  background: var(--spring-status-offline-bg);
  color: var(--spring-danger);
  border: 1px solid var(--spring-status-offline-border);
  white-space: nowrap;
  flex-shrink: 0;
}

.status-text {
  overflow: hidden;
  text-overflow: ellipsis;
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: currentColor;
  flex-shrink: 0;
}

.status.online {
  background: var(--spring-green-light);
  color: var(--spring-green-dark);
  border-color: var(--spring-status-online-border);
}

@media (max-width: 900px) {
  .topbar-inner {
    grid-template-columns: 1fr;
  }

  .brand {
    width: auto;
    min-width: 0;
  }

  .brand p {
    max-width: none;
  }

  .nav {
    flex-wrap: wrap;
  }

  .topbar-controls {
    width: 100%;
    min-width: 0;
    flex: 1 1 auto;
    justify-content: flex-end;
  }
}
</style>
