<script setup>
defineProps({
  links: {
    type: Array,
    required: true
  },
  copiedCode: {
    type: String,
    default: ''
  }
})

defineEmits(['copy'])

function shortLink(code) {
  return `${window.location.origin}/r/${code}`
}

function destinationLabel(value) {
  try {
    const url = new URL(value)
    const path = url.pathname === '/' ? '' : url.pathname
    return `${url.hostname.replace(/^www\./, '')}${path}`
  } catch {
    return value
  }
}
</script>

<template>
  <section class="recent" aria-labelledby="recent-title">
    <div class="recent__head">
      <h2 id="recent-title">Recent links</h2>
      <span>Saved in this browser</span>
    </div>

    <ul class="recent__list">
      <li v-for="link in links" :key="link.shortUrl" class="recent__row">
        <a
          class="recent__code"
          :href="shortLink(link.shortUrl)"
          target="_blank"
          rel="noopener noreferrer"
        >
          /r/{{ link.shortUrl }}
        </a>

        <span class="recent__dest" :title="link.longUrl">
          {{ destinationLabel(link.longUrl) }}
        </span>

        <span class="recent__clicks">
          {{ link.noOfClicks }} {{ link.noOfClicks === 1 ? 'click' : 'clicks' }}
        </span>

        <button
          class="icon-btn"
          type="button"
          :aria-label="copiedCode === link.shortUrl ? 'Short link copied' : `Copy short link ${link.shortUrl}`"
          @click="$emit('copy', link)"
        >
          <svg
            v-if="copiedCode === link.shortUrl"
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
          <svg
            v-else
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
        </button>
      </li>
    </ul>
  </section>
</template>
