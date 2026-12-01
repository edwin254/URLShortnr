<script setup>
import { computed, ref } from 'vue'
import { storeToRefs } from 'pinia'
import { useUrlStore } from '../stores/urlStore'

const store = useUrlStore()
const { creating, createError } = storeToRefs(store)

const longUrl = ref('')
const localError = ref('')

const message = computed(() => localError.value || createError.value)

function validate(value) {
  const trimmed = value.trim()

  if (!trimmed) return 'Enter a URL to shorten.'
  if (trimmed.length > 2048) return 'That URL is longer than 2,048 characters.'

  let parsed
  try {
    parsed = new URL(trimmed)
  } catch {
    return 'Enter a complete URL, including https://.'
  }

  if (parsed.protocol !== 'http:' && parsed.protocol !== 'https:') {
    return 'Only http:// and https:// links are supported.'
  }

  if (
    parsed.origin === window.location.origin &&
    /^\/r\/[A-Za-z0-9-]{1,20}\/?$/.test(parsed.pathname)
  ) {
    return 'That is already a short link. Paste the original URL instead.'
  }

  return ''
}

async function handleSubmit() {
  if (creating.value) return

  localError.value = validate(longUrl.value)
  if (localError.value) return

  const created = await store.shorten(longUrl.value.trim())
  if (created) longUrl.value = ''
}

function handleInput() {
  if (localError.value) localError.value = ''
  if (createError.value) createError.value = ''
}
</script>

<template>
  <form class="shorten" novalidate @submit.prevent="handleSubmit">
    <div class="field" :class="{ 'field--invalid': message }">
      <label class="field__label" for="long-url">Destination URL</label>

      <div class="field__frame">
        <svg
          class="field__icon"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          stroke-width="1.7"
          stroke-linecap="round"
          stroke-linejoin="round"
          aria-hidden="true"
        >
          <path d="M10 13a5 5 0 0 0 7.54.54l3-3a5 5 0 0 0-7.07-7.07l-1.72 1.71" />
          <path d="M14 11a5 5 0 0 0-7.54-.54l-3 3a5 5 0 0 0 7.07 7.07l1.71-1.71" />
        </svg>

        <input
          id="long-url"
          v-model="longUrl"
          class="field__input"
          type="url"
          name="longUrl"
          inputmode="url"
          autocomplete="url"
          spellcheck="false"
          placeholder="https://example.com/the-page-to-share"
          :aria-invalid="Boolean(message)"
          :aria-describedby="message ? 'url-hint url-error' : 'url-hint'"
          @input="handleInput"
        />
      </div>
    </div>

    <p id="url-hint" class="field__hint">
      http:// or https:// · up to 2,048 characters
    </p>

    <p v-if="message" id="url-error" class="field__error" role="alert">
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
      <span>{{ message }}</span>
    </p>

    <button
      class="btn btn--primary shorten__submit"
      type="submit"
      :disabled="creating"
    >
      <span v-if="creating" class="spinner" aria-hidden="true"></span>
      <span>{{ creating ? 'Shortening…' : 'Shorten link' }}</span>
      <svg
        v-if="!creating"
        class="btn__arrow"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="1.9"
        stroke-linecap="round"
        stroke-linejoin="round"
        aria-hidden="true"
      >
        <path d="M5 12h14" />
        <path d="m13 6 6 6-6 6" />
      </svg>
    </button>
  </form>
</template>
