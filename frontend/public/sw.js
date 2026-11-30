/**
 * 슬개 오디세이 서비스 워커 (범위 /)
 * - FCM 웹 푸시(data 메시지)를 받아 안드로이드 시스템 알림으로 표시한다.
 *   앱이 열려 있든 닫혀 있든 여기서만 표시하므로 같은 알림이 두 번 뜨지 않는다.
 *   같은 알림 ID 는 같은 tag 라서 한 칸에만 보인다. (재전송돼도 덮어씀)
 * - 알림을 누르면 앱 안의 허용된 경로로만 이동한다. (외부 주소로는 이동하지 않음)
 * - API 응답이나 개인 데이터는 캐시하지 않는다. (fetch 처리 없음)
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see "pushClient.js"
 */

self.addEventListener('install', () => self.skipWaiting())
self.addEventListener('activate', (event) => event.waitUntil(self.clients.claim()))

// "/" 로 시작하는 앱 내부 경로만 허용한다 ("//" 나 "\" 는 외부 주소가 될 수 있어 거부)
function safeLink(link) {
  if (typeof link !== 'string' || !link.startsWith('/') || link.startsWith('//') || link.includes('\\') || link.includes(':')) {
    return '/'
  }
  return link
}

self.addEventListener('push', (event) => {
  let payload
  try {
    payload = event.data ? event.data.json() : {}
  } catch {
    return
  }
  // FCM 웹 푸시는 { data: {...} } 형태로 온다
  const data = payload.data || payload
  if (!data.title) return
  const options = {
    body: data.body || '',
    icon: '/icons/icon-192.png',
    badge: '/icons/favicon-32.png',
    tag: `odsy-${data.notificationId || Date.now()}`,
    timestamp: data.sentAt ? Date.parse(data.sentAt) : Date.now(),
    data: { link: safeLink(data.link), notificationId: data.notificationId },
  }
  event.waitUntil(
    (async () => {
      await self.registration.showNotification(data.title, options)
      // 열려 있는 화면에 알려 벨 숫자를 바로 새로고침하게 한다
      const windows = await self.clients.matchAll({ type: 'window', includeUncontrolled: true })
      windows.forEach((client) => client.postMessage({ type: 'odsy-push', notificationId: data.notificationId }))
    })(),
  )
})

self.addEventListener('notificationclick', (event) => {
  event.notification.close()
  const link = safeLink(event.notification.data && event.notification.data.link)
  event.waitUntil(
    (async () => {
      const target = new URL(link, self.location.origin).href
      const windows = await self.clients.matchAll({ type: 'window', includeUncontrolled: true })
      const same = windows.find((client) => new URL(client.url).origin === self.location.origin)
      if (same) {
        await same.focus()
        if ('navigate' in same) await same.navigate(target).catch(() => undefined)
        return
      }
      await self.clients.openWindow(target)
    })(),
  )
})
