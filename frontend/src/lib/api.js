const API_BASE = (import.meta.env.VITE_API_BASE ?? '').replace(/\/$/, '')

async function requestWithStatus(path, options = {}) {
  const config = {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(options.headers ?? {})
    }
  }

  let response
  try {
    response = await fetch(`${API_BASE}${path}`, config)
  } catch {
    throw new Error(
      'Could not reach the API. Is the Spring Boot server running on port 8080?'
    )
  }

  const text = await response.text()
  let body = null

  if (text) {
    try {
      body = JSON.parse(text)
    } catch {
      body = null
    }
  }

  if (!response.ok) {
    throw new Error(
      body?.message ||
        body?.detail ||
        `The server returned status ${response.status}.`
    )
  }

  return { body, status: response.status }
}

async function request(path, options) {
  const { body } = await requestWithStatus(path, options)
  return body
}

export async function createShortUrl(longUrl) {
  const { body, status } = await requestWithStatus('/api/urls', {
    method: 'POST',
    body: JSON.stringify({ longUrl })
  })

  return {
    ...body,
    reused: status === 200
  }
}

export function fetchStats(shortUrlOrCode) {
  return request(
    `/api/urls/stats?shortUrl=${encodeURIComponent(shortUrlOrCode)}`
  )
}
