<script setup>
import { computed, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { useUrlStore } from '../stores/urlStore'

const store = useUrlStore()
const { lookingUp, lookupError, lookupResult, copiedCode, refreshingCode } = storeToRefs(store)

const input = ref('')

const copied = computed(
  () => lookupResult.value && copiedCode.value === lookupResult.value.shortUrl
)

const refreshing = computed(
  () => lookupResult.value && refreshingCode.value === lookupResult.value.shortUrl
)

const expiryLabel = computed(() => {
  if (!lookupResult.value) return ''
  if (lookupResult.value.expired) return 'This link has expired.'
  if (!lookupResult.value.expirationTime) return 'No expiration set.'

  const formatted = new Intl.DateTimeFormat(undefined, {
    dateStyle: 'medium',
    timeStyle: 'short'
  }).format(new Date(lookupResult.value.expirationTime))

  return `Expires ${formatted}`
})

async function handleSubmit() {
  if (lookingUp.value) return
  await store.lookup(input.value)
}

function refresh() {
  if (lookupResult.value) {
    store.refreshLink(lookupResult.value)
  }
}
</script>

<template>
  <section class="lookup" aria-labelledby="lookup-title">
    <div class="lookup__head">
      <h2 id="lookup-title">Check a link</h2>
      <p>
        Paste a code or a full short link to see where it points and how many
        times it has been clicked.
      </p>
    </div>

    <form class="lookup__form" @submit.prevent="handleSubmit">
      <label class="sr-only" for="lookup-code">Short code or short link</label>
      <input
        id="lookup-code"
        v-model="input"
        class="lookup__input"
        type="text"
        name="shortUrl"
        autocomplete="off"
        spellcheck="false"
        placeholder="e.g. 7k2m9x or /r/7k2m9x"
        aria-describedby="lookup-hint"
      />
      <button class="btn btn--outline" type="submit" :disabled="lookingUp">
        <span v-if="lookingUp" class="spinner" aria-hidden="true"></span>
        <span>{{ lookingUp ? 'Checking…' : 'Check clicks' }}</span>
      </button>
    </form>

    <p id="lookup-hint" class="lookup__hint">
      Accepts a bare code, /r/{code}, or a full short URL.
    </p>

    <p v-if="lookupError" class="field__error" role="alert">
      <svg
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="1.8"
        stroke-linecap="round"
        stroke-linejoin="round"
        aria-hidden="true"
      >
        <circle cx="12" cy="12" r="9" />
        <path d="M12 7.5v5" />
        <path d="M12 16.4h.01" />
      </svg>
      <span>{{ lookupError }}</span>
    </p>

    <Transition name="reveal">
      <div v-if="lookupResult" class="lookup__result" aria-live="polite">
        <div class="clicks">
          <span class="clicks__value">{{ lookupResult.noOfClicks }}</span>
          <span class="clicks__label">
            {{ lookupResult.noOfClicks === 1 ? 'click' : 'clicks' }}
          </span>
        </div>

        <div class="lookup__detail">
          <p class="lookup__code">/r/{{ lookupResult.shortUrl }}</p>

          <a
            class="lookup__destination"
            :href="lookupResult.longUrl"
            target="_blank"
            rel="noopener noreferrer"
          >
            {{ lookupResult.longUrl }}
          </a>

          <div class="lookup__actions">
            <a
              class="text-link"
              :href="lookupResult.longUrl"
              target="_blank"
              rel="noopener noreferrer"
            >
              Open destination
              <svg
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="1.9"
                stroke-linecap="round"
                stroke-linejoin="round"
                aria-hidden="true"
              >
                <path d="M7 17 17 7" />
                <path d="M8 7h9v9" />
              </svg>
            </a>

            <button class="text-link" type="button" @click="store.copy(lookupResult)">
              <svg
                v-if="!copied"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="1.7"
                stroke-linecap="round"
                stroke-linejoin="round"
                aria-hidden="true"
              >
                <rect x="9" y="9" width="11" height="11" rx="2" />
                <path d="M15 9V6a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v7a2 2 0 0 0 2 2h3" />
              </svg>
              <svg
                v-else
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="2"
                stroke-linecap="round"
                stroke-linejoin="round"
                aria-hidden="true"
              >
                <path d="m5 12 4.5 4.5L19 7" />
              </svg>
              {{ copied ? 'Copied' : 'Copy short link' }}
            </button>

            <button class="text-link" type="button" :disabled="refreshing" @click="refresh">
              <svg
                :class="{ 'is-spinning': refreshing }"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="1.8"
                stroke-linecap="round"
                stroke-linejoin="round"
                aria-hidden="true"
              >
                <path d="M20 11a8 8 0 1 0-2.34 5.66" />
                <path d="M20 4v7h-7" />
              </svg>
              {{ refreshing ? 'Refreshing…' : 'Refresh clicks' }}
            </button>
          </div>

          <p class="lookup__expiry" :class="{ 'lookup__expiry--expired': lookupResult.expired }">
            {{ expiryLabel }}
          </p>
        </div>
      </div>
    </Transition>

    <p class="sr-only" aria-live="polite">
      {{ copied ? 'Short link copied to clipboard.' : '' }}
    </p>
  </section>
</template>
