/* global SHELL_VERSION, SHELL_ASSETS, clients */
const prefix = 'odyssey-research-shell-'
const shell = prefix + SHELL_VERSION
const assets = new Set(SHELL_ASSETS)

self.addEventListener('install', (event) => {
  event.waitUntil((async () => {
    const cache = await caches.open(shell)
    await cache.addAll(['/', ...assets])
    await self.skipWaiting()
  })())
})

self.addEventListener('activate', (event) => {
  event.waitUntil((async () => {
    for (const name of await caches.keys()) {
      if (name.startsWith(prefix) && name !== shell) await caches.delete(name)
    }
    await clients.claim()
  })())
})

self.addEventListener('fetch', (event) => {
  const { request } = event
  const url = new URL(request.url)
  if (request.method !== 'GET' || url.origin !== self.location.origin) return
  if (assets.has(url.pathname)) {
    event.respondWith(caches.open(shell).then(async (cache) => (await cache.match(request)) ?? fetch(request)))
  } else if (request.mode === 'navigate' && !url.pathname.startsWith('/api/') && !url.pathname.startsWith('/_odyssey/')) {
    event.respondWith((async () => {
      const abort = new AbortController()
      const timeout = setTimeout(() => abort.abort(), 5000)
      try {
        const response = await fetch(request, { signal: abort.signal })
        if (response.status < 500) return response
      } catch {
        // A disconnected device can still launch the saved application.
      } finally {
        clearTimeout(timeout)
      }
      const cache = await caches.open(shell)
      return (await cache.match('/')) ?? Response.error()
    })())
  }
})
