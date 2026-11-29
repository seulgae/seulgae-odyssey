/**
 * 뽀모도로 완료 알림에서 실행 중인 타이머 화면으로 돌아간다.
 * @author seulgae
 * @version 1.0, 완료 알림 클릭 동작 추가
 * @see "PomodoroPage"
 */
self.addEventListener('notificationclick', (event) => {
  event.notification.close()
  event.waitUntil((async () => {
    const windows = await self.clients.matchAll({ type: 'window', includeUncontrolled: true })
    const timer = windows.find((client) => new URL(client.url).pathname === '/pomodoro')
    if (timer) await timer.focus()
    else await self.clients.openWindow('/pomodoro')
  })())
})
