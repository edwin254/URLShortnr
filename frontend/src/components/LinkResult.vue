<script setup>
import { computed } from 'vue'

const props = defineProps({
  link: {
    type: Object,
    required: true
  },
  copied: {
    type: Boolean,
    default: false
  },
  refreshing: {
    type: Boolean,
    default: false
  }
})

defineEmits(['copy', 'dismiss', 'refresh'])

const expiresLabel = computed(() => {
  if (!props.link.expirationTime) return 'Never'

  return new Intl.DateTimeFormat(undefined, {
    dateStyle: 'medium',
    timeStyle: 'short'
  }).format(new Date(props.link.expirationTime))
})
</script>

<template>
  <section class="result" aria-live="polite">
    <div class="result__top">
      <p class="result__label">
        {{ link.reused ? 'Existing short link' : 'Short link ready' }}
      </p>

      <button
        class="result__close"
        type="button"
        aria-label="Dismiss result"
        @click="$emit('dismiss')"
      >
        <svg
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          stroke-width="1.8"
          stroke-linecap="round"
          aria-hidden="true"
        >
          <path d="M6 6l12 12M18 6 6 18" />
        </svg>
      </button>
    </div>

    <div class="result__main">
      <a
        class="result__url"
        :href="link.fullShortUrl"
        :title="link.fullShortUrl"
        target="_blank"
        rel="noopener noreferrer"
      >
        <span class="result__slash">/r/</span><span class="result__code">{{ link.shortUrl }}</span>
      </a>

      <button
        class="btn btn--accent"
        type="button"
        :aria-label="copied ? 'Short link copied' : 'Copy short link'"
        @click="$emit('copy')"
      >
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
        <span>{{ copied ? 'Copied' : 'Copy link' }}</span>
      </button>
    </div>

    <dl class="result__meta">
      <div class="result__meta-item">
        <dt>Clicks</dt>
        <dd class="result__clicks">
          <span>{{ link.noOfClicks }}</span>
          <button
            class="result__refresh"
            type="button"
            :disabled="refreshing"
            :aria-label="refreshing ? 'Refreshing click count' : 'Refresh click count'"
            title="Updates automatically every 10 seconds"
            @click="$emit('refresh')"
          >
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
          </button>
        </dd>
      </div>

      <div class="result__meta-item result__meta-item--wide">
        <dt>Destination</dt>
        <dd :title="link.longUrl">{{ link.longUrl }}</dd>
      </div>

      <div class="result__meta-item">
        <dt>Expires</dt>
        <dd>{{ expiresLabel }}</dd>
      </div>
    </dl>

    <p v-if="link.reused" class="result__note">
      This URL was already shortened, so the existing link was reused.
    </p>

    <p class="sr-only" aria-live="polite">
      {{ copied ? 'Short link copied to clipboard.' : '' }}
    </p>
  </section>
</template>
