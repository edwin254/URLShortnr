<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { useUrlStore } from './stores/urlStore'
import ShortenForm from './components/ShortenForm.vue'
import LinkResult from './components/LinkResult.vue'
import LookupPanel from './components/LookupPanel.vue'
import RecentLinks from './components/RecentLinks.vue'

const store = useUrlStore()
const { activeLink, recent, copiedCode, refreshingCode } = storeToRefs(store)
const ready = ref(false)

let refreshTimer = null

function refreshVisibleStats() {
  if (document.visibilityState === 'visible') {
    store.refreshAllStats()
  }
}

onMounted(() => {
  window.requestAnimationFrame(() => {
    ready.value = true
  })

  store.refreshAllStats()
  refreshTimer = window.setInterval(refreshVisibleStats, 10000)
  document.addEventListener('visibilitychange', refreshVisibleStats)
})

onUnmounted(() => {
  window.clearInterval(refreshTimer)
  document.removeEventListener('visibilitychange', refreshVisibleStats)
})
</script>

<template>
  <a class="skip-link" href="#main">Skip to the shortener</a>

  <div class="shell" :class="{ 'is-ready': ready }">
    <aside class="rail">
      <div class="rail__top">
        <a class="brand" href="/" aria-label="URL Shortener, home">
          <span class="brand__mark" aria-hidden="true">
            <svg
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="2"
              stroke-linecap="round"
              stroke-linejoin="round"
            >
              <path d="M5 19 19 5" />
              <path d="M9 5h10v10" />
            </svg>
          </span>
          <span class="brand__text">URL Shortener</span>
        </a>

        <p class="rail__tag">Spring Boot 4 · Vue 3</p>
      </div>

      <div class="rail__body">
        <h1 class="rail__title">
          Long links,<br />
          <span class="rail__accent">cut to size.</span>
        </h1>

        <p class="rail__lede">
          Drop in any URL. Get a short, trackable link and watch every click
          land.
        </p>

        <div class="route" aria-hidden="true">
          <span class="route__from">example.com/a-long-story</span>
          <span class="route__line"></span>
          <span class="route__code"><span>/r/</span>7k2m9x</span>
        </div>
      </div>

      <div class="rail__foot">
        <span class="rail__signal" aria-hidden="true"></span>
        <span>Local API · :8080</span>
      </div>
    </aside>

    <main id="main" class="workspace">
      <header class="workspace__head">
        <h2>Shorten a URL</h2>
        <p>Paste the destination. We mint a unique code and count every redirect.</p>
      </header>

      <ShortenForm />

      <Transition name="reveal">
        <LinkResult
          v-if="activeLink"
          :link="activeLink"
          :copied="copiedCode === activeLink.shortUrl"
          :refreshing="refreshingCode === activeLink.shortUrl"
          @copy="store.copy(activeLink)"
          @dismiss="store.dismissActive"
          @refresh="store.refreshLink(activeLink)"
        />
      </Transition>

      <LookupPanel />

      <RecentLinks
        v-if="recent.length"
        :links="recent"
        :copied-code="copiedCode"
        @copy="store.copy($event)"
      />

      <footer class="workspace__foot">
        <p>Every redirect increments a counter in the local database.</p>
        <p>Spring Boot 4.2 · Pinia</p>
      </footer>
    </main>
  </div>
</template>
