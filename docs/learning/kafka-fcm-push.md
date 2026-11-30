# 학습 노트: Outbox · Kafka · FCM 으로 만든 모바일 푸시

## 1. 출발점: 기존 시스템 분석

- 알림 기능이 **없었다.** 헤더 벨은 비활성, 뽀모도로만 브라우저 Notification 을 썼다.
- 그래서 "기존 알림 재사용" 대신 **최소한의 알림 본체**(알림 테이블·벨 목록·설정)를 먼저 만들고, 푸시는 그 위의 **추가 채널**로 얹었다.
- 마감 데이터는 날짜만 있고 시각이 없어, 알림은 **매일 아침 요약 1건**(사용자 결정)으로 시작했다.

## 2. 최종 구조

```
DailySummaryScheduler (10분마다)
  └ NotificationService.create  ─┐ 같은 DB 트랜잭션
        ├ tb_odsy_notification  │  (웹 벨 목록의 원본)
        └ tb_odsy_outbox_event ─┘  (푸시 요청 이벤트)
OutboxPublishScheduler (5초마다) → KafkaTemplate.send().get()  → PUBLISHED
  Kafka topic notification.push.requested (key = memberId)
PushRequestedConsumer (group odyssey-push)
  └ PushDispatchService → 기기마다 FCM 발송 (tb_odsy_push_delivery 로 중복 방지)
FCM → 안드로이드 크롬의 Service Worker(/sw.js) → showNotification → 알림창·잠금 화면
```

## 3. 왜 Kafka 인가 (그리고 어디까지만 쓰나)

- 알림을 만드는 쪽(스케줄러·서비스)이 **FCM 응답을 기다리지 않게** 비동기로 분리한다. FCM 이 느리거나 죽어도 알림 저장은 즉시 끝난다.
- 실패한 발송을 **재시도·DLT**로 다루는 표준적인 틀을 쓴다.
- 슬개 연구소에 이미 Kafka 가 있어 **추가 인프라·비용이 0**이다.
- Kafka 는 서버 내부의 메시지 통로일 뿐, 휴대폰과 직접 통신하지 않는다. 휴대폰까지는 **FCM** 이 전달한다.

## 4. Kafka 기본 개념

| 개념 | 이 프로젝트에서 |
|---|---|
| Topic | 메시지를 담는 이름 붙은 로그. `notification.push.requested`, `notification.push.dlt` |
| Partition | 토픽을 나눈 단위. 순서는 파티션 안에서만 보장. 지금은 1개(소규모) |
| Key | 같은 키는 같은 파티션으로 → 같은 회원의 이벤트 순서 유지. key = memberId |
| Producer | 메시지를 보내는 쪽. `acks=all`, `enable.idempotence=true` 로 브로커 재전송 중복을 막음 |
| Consumer Group | 같은 그룹의 소비자들이 파티션을 나눠 읽음. `odyssey-push` |
| Offset | 그룹이 어디까지 읽었는지. 처리가 **끝난 뒤** 커밋(`ack-mode: record`) → 처리 중 죽으면 다시 읽음 |

## 5. Transactional Outbox 패턴

문제: "DB 에 알림 저장" 과 "Kafka 에 발행" 은 서로 다른 시스템이라 한 트랜잭션으로 묶을 수 없다.
- 저장 후 발행 전에 죽으면 → 알림은 있는데 푸시가 영영 안 감
- 발행 후 DB 롤백되면 → 없는 알림의 푸시가 감

해결: 발행할 이벤트를 **같은 DB 트랜잭션**에 `outbox` 행으로 함께 저장한다. 별도의 발행기가 그 행을 읽어 Kafka 로 보내고, **브로커가 받았다고 응답한 뒤에만** PUBLISHED 로 바꾼다.
- 장애 중에는 PENDING 으로 남아 있다가 나중에 보내진다 (지수 backoff, 최대 10회)
- Debezium 같은 CDC 대신 **Polling Publisher**(5초 주기 조회)를 썼다. 이 규모에서는 충분하고 인프라가 늘지 않는다.

## 6. At-least-once 와 멱등성

Kafka 소비는 "최소 한 번": 처리 후 오프셋 커밋 전에 죽으면 같은 메시지를 다시 받는다. Outbox 발행도 "보냈는데 응답 전에 죽음" 이면 두 번 갈 수 있다.
그래서 **소비자가 멱등**해야 한다.
- `tb_odsy_push_delivery (notification_id, push_device_id)` unique → 이미 `SENT` 인 기기는 건너뜀
- 일부 기기만 실패하면 그 기기만 다시 시도
- 한계: FCM 이 받은 직후 DB 기록 전에 죽으면 그 기기에 한 번 더 갈 수 있다 → 서비스 워커가 `tag = odsy-{알림ID}` 로 표시해 **같은 알림은 한 칸에 덮어씀**
- 알림 생성 자체도 `(member_id, dedup_key)` unique 로 하루 한 번만 만들어짐

## 7. 재시도와 DLT

| 오류 | 처리 |
|---|---|
| 형식이 잘못된 메시지 | 재시도 없이 바로 DLT (`InvalidPushEventException` = not retryable) |
| FCM 일시 장애(UNAVAILABLE, INTERNAL, QUOTA_EXCEEDED, 네트워크) | 1·2·4초 간격 3회 재시도 → DLT |
| 무효 토큰(UNREGISTERED, SENDER_ID_MISMATCH) | 재시도 안 함, 기기 비활성화 |
| 영구 오류(INVALID_ARGUMENT, 인증 설정) | 재시도 안 함, 실패로 기록 |

별도 재시도 토픽 대신 Spring Kafka `DefaultErrorHandler` + `ExponentialBackOffWithMaxRetries` + `DeadLetterPublishingRecoverer` 를 썼다. 무한 재시도가 없다.

## 8. FCM 과 Registration Token

- 브라우저가 Push 서비스에 구독하면 FCM 이 그 구독을 가리키는 **등록 토큰**을 준다. 서버는 이 토큰으로 "이 기기에 보내 줘" 라고 FCM 에 요청한다.
- 토큰은 기기·브라우저·앱 설치마다 다르고, 바뀌거나 무효가 될 수 있다 → 앱을 열 때 다시 받아 바뀌었으면 갱신, FCM 이 무효라고 하면 비활성화.
- 토큰은 한 회원에게만 속한다. 같은 기기에서 다른 계정으로 로그인해 등록하면 소유가 옮겨지고, 로그아웃 때 해제한다.
- FCM 의 "성공" 은 **FCM 이 받았다**는 뜻이지 기기에 표시됐다는 뜻이 아니다. 읽음도 아니다.

## 9. PWA 와 Service Worker

- Service Worker 는 페이지와 별개로 브라우저가 실행하는 스크립트라, **앱을 닫아도** push 이벤트를 받을 수 있다.
- 메시지는 **data 전용**으로 보내고, 표시는 서비스 워커 한 곳에서만 한다. 그래서 앱이 열려 있든 닫혀 있든 같은 방식으로 한 번만 뜬다.
- 알림을 누르면 앱 내부 경로(`/` 로 시작)만 열고, 외부 주소로는 이동하지 않는다.
- 서비스 워커는 fetch 를 가로채지 않으므로 API 응답·개인 데이터를 캐시하지 않는다.

## 10. 개발·운영 격리와 비용

- dev·prd 서버가 Kafka 브로커·DB 를 각자 가지므로 이벤트가 섞이지 않는다.
- Firebase 프로젝트도 dev·prd 로 나눠, 개발 기기 토큰으로 운영 알림이 가지 않는다.
- 같은 프론트 이미지를 두 서버가 쓰므로, Firebase 웹 설정은 빌드에 넣지 않고 서버가 `/api/v1/push/config` 로 내려준다.
- FCM 무료, Kafka·PostgreSQL 은 기존 것 → 추가 비용 0원.

## 11. 한계와 개선 가능성

- 완전한 한 번 전달(exactly-once)은 불가 → tag 로 표시 중복만 완화
- iOS 는 홈 화면에 설치한 웹앱에서만 일부 지원(보장 범위 밖)
- 아침 요약 외 알림 종류(마감 당일 개별 알림 등)는 `NotificationType` + 생성 로직 추가로 확장 가능
- 사용자가 많아지면 파티션 수를 늘리고 소비자 동시성을 높이면 된다 (key = memberId 라 회원별 순서는 유지)
