<script setup lang="ts">
import { computed, onMounted, onUnmounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { api } from './api/client'
import { logout, restoreSession } from './stores/auth'
import { loadSite } from './stores/site'
import { detectBackend, isStaticMode, STATIC_NOTICE } from './stores/runtime'
import { notify } from './stores/toast'
import { startVisitorCounter } from './utils/visitorCounter'
import SkyScene from './components/SkyScene.vue'
import WindValleyScene from './components/WindValleyScene.vue'
import SiteHeader from './components/SiteHeader.vue'
import SiteFooter from './components/SiteFooter.vue'
import AuthModal from './components/AuthModal.vue'
import ToastStack from './components/ToastStack.vue'
import FloatTools from './components/FloatTools.vue'

const route = useRoute()
const isHome = computed(() => route.name === 'home')
let staticNoticeShown = false

watch(isStaticMode, (staticMode) => {
  if (staticMode && !staticNoticeShown) {
    staticNoticeShown = true
    notify(STATIC_NOTICE, 'warn', 7000)
  }
})

function onUnauthorized() {
  logout()
}

onMounted(async () => {
  window.addEventListener('yunduan:unauthorized', onUnauthorized)
  await restoreSession()
  await detectBackend()
  loadSite()
  startVisitorCounter()
  if (!sessionStorage.getItem('yunduan.visit')) {
    sessionStorage.setItem('yunduan.visit', '1')
    api.trackVisit()
  }
})

onUnmounted(() => {
  window.removeEventListener('yunduan:unauthorized', onUnauthorized)
})
</script>

<template>
  <SkyScene v-if="!isHome" />
  <WindValleyScene v-if="isHome" />
  <SiteHeader />
  <main>
    <RouterView v-slot="{ Component, route }">
      <component :is="Component" :key="route.path" class="route-view" />
    </RouterView>
  </main>
  <SiteFooter />
  <FloatTools />
  <AuthModal />
  <ToastStack />
</template>
