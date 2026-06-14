import { createRouter, createWebHistory } from 'vue-router'
import ChatPage from './views/ChatPage.vue'
import DocumentsPage from './views/DocumentsPage.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', name: 'documents', component: DocumentsPage },
    { path: '/chat', name: 'chat', component: ChatPage }
  ]
})

export default router
