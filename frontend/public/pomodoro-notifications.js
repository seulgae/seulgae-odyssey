/**
 * 예전 뽀모도로 완료 알림용 서비스 워커를 지우는 자리.
 * 이미 이 워커를 등록한 브라우저가 업데이트를 확인하면, 스스로 등록을 해제한다.
 * @author seulgae
 * @version 1.1, 뽀모도로 타이머 제거
 */
self.addEventListener('install', () => self.skipWaiting())
self.addEventListener('activate', (event) => event.waitUntil(self.registration.unregister()))
