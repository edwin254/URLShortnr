import { ref } from 'vue'
import { defineStore } from 'pinia'
import { createShortUrl, fetchStats } from '../lib/api'

const HISTORY_KEY = 'url-shortener:recent'
const MAX_HISTORY = 6

function shortLinkFor(code) {
  return `${window.location.origin}/r/${code}`
}

function normalizeUrl(value) {
  try {
    return new URL(value.trim()).href
  } catch {
    return value.trim()
  }
}

function loadHistory() {
  try {
    const raw = window.localStorage.getItem(HISTORY_KEY)
    const parsed = raw ? JSON.parse(raw) : []
    if (!Array.isArray(parsed)) return []
    return parsed.slice(0, MAX_HISTORY).map((item) => ({
      ...item,
      fullShortUrl: shortLinkFor(item.shortUrl)
    }))
  } catch {
    return []
  }
}

export const useUrlStore = defineStore('urls', () => {
  const recent = ref(loadHistory())
  const activeLink = ref(null)
  const lookupResult = ref(null)
  const creating = ref(false)
  const lookingUp = ref(false)
  const createError = ref('')
  const lookupError = ref('')
  const copiedCode = ref('')
  const refreshingCode = ref('')

  let copyTimer = null

  function persistHistory() {
    try {
      window.localStorage.setItem(HISTORY_KEY, JSON.stringify(recent.value))
    } catch {
      // Storage can be unavailable in private mode; the session still works.
    }
  }

  function augment(link) {
    return {
      ...link,
      fullShortUrl: shortLinkFor(link.shortUrl)
    }
  }

  function statLink(stats) {
    return {
      shortUrl: stats.shortCode,
      longUrl: stats.longUrl,
      noOfClicks: stats.clicks,
      expirationTime: stats.expirationTime,
      expired: stats.expired
    }
  }

  function remember(link) {
    recent.value = [
      link,
      ...recent.value.filter((item) => item.shortUrl !== link.shortUrl)
    ].slice(0, MAX_HISTORY)
    persistHistory()
  }

  function updateKnownLink(updated) {
    if (activeLink.value?.shortUrl === updated.shortUrl) {
      activeLink.value = { ...activeLink.value, ...updated }
    }

    if (lookupResult.value?.shortUrl === updated.shortUrl) {
      lookupResult.value = { ...lookupResult.value, ...updated }
    }

    const index = recent.value.findIndex(
      (item) => item.shortUrl === updated.shortUrl
    )

    if (index !== -1) {
      const next = [...recent.value]
      next[index] = { ...next[index], ...updated }
      recent.value = next
      persistHistory()
    }
  }

  async function refreshLink(link) {
    const code = link?.shortUrl
    if (!code || refreshingCode.value === code) return null

    refreshingCode.value = code

    try {
      const updated = augment(statLink(await fetchStats(code)))
      updateKnownLink(updated)
      return updated
    } catch {
      // A background refresh must not replace useful state with an error.
      return null
    } finally {
      if (refreshingCode.value === code) {
        refreshingCode.value = ''
      }
    }
  }

  async function refreshAllStats() {
    const links = new Map()

    if (activeLink.value) links.set(activeLink.value.shortUrl, activeLink.value)
    if (lookupResult.value) links.set(lookupResult.value.shortUrl, lookupResult.value)

    for (const link of recent.value) {
      if (!links.has(link.shortUrl)) links.set(link.shortUrl, link)
    }

    await Promise.allSettled(
      [...links.values()].map((link) => refreshLink(link))
    )
  }

  async function shorten(longUrl) {
    createError.value = ''
    const trimmed = longUrl.trim()
    const known = recent.value.find(
      (item) => normalizeUrl(item.longUrl) === normalizeUrl(trimmed)
    )

    if (known) {
      const link = { ...known, longUrl: trimmed, reused: true }
      activeLink.value = link
      remember(link)
      await refreshLink(link)
      return activeLink.value
    }

    creating.value = true

    try {
      const link = augment(await createShortUrl(trimmed))
      activeLink.value = link
      remember(link)
      return link
    } catch (error) {
      createError.value = error.message
      return null
    } finally {
      creating.value = false
    }
  }

  async function lookup(rawCode) {
    lookupError.value = ''
    lookupResult.value = null

    if (!String(rawCode ?? '').trim()) {
      lookupError.value = 'Paste a short code or short link to look it up.'
      return null
    }

    lookingUp.value = true

    try {
      const result = augment(statLink(await fetchStats(rawCode)))
      lookupResult.value = result

      if (recent.value.some((item) => item.shortUrl === result.shortUrl)) {
        remember({ ...result, reused: true })
      }

      return result
    } catch (error) {
      lookupError.value = error.message
      return null
    } finally {
      lookingUp.value = false
    }
  }

  async function copy(link) {
    const value = link.fullShortUrl ?? shortLinkFor(link.shortUrl)

    try {
      await navigator.clipboard.writeText(value)
    } catch {
      const textarea = document.createElement('textarea')
      textarea.value = value
      textarea.setAttribute('readonly', '')
      textarea.style.position = 'fixed'
      textarea.style.opacity = '0'
      document.body.appendChild(textarea)
      textarea.select()
      document.execCommand('copy')
      textarea.remove()
    }

    copiedCode.value = link.shortUrl
    window.clearTimeout(copyTimer)
    copyTimer = window.setTimeout(() => {
      copiedCode.value = ''
    }, 1800)
  }

  function dismissActive() {
    activeLink.value = null
  }

  return {
    recent,
    activeLink,
    lookupResult,
    creating,
    lookingUp,
    createError,
    lookupError,
    copiedCode,
    refreshingCode,
    shorten,
    lookup,
    copy,
    refreshLink,
    refreshAllStats,
    dismissActive
  }
})
