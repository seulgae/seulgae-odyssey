# 모바일 시스템 푸시 알림 (Outbox → Kafka → FCM) 설계

- 작성일: 2026-11-30
- 상태: 승인됨 (사용자: "A로 가자", 설계 요약 "시작해")
- 원 요구사항: 사용자 붙여넣기 "Kafka 기반 모바일 시스템 푸시 알림 기능 구현" (15개 절)

## 1. 목적

웹앱을 닫아도 안드로이드 알림창·잠금 화면으로 오디세이 알림을 받는다. 네이티브 앱 없이 PWA + Service Worker + FCM,
발송은 슬개 연구소의 기존 Kafka를 거치는 이벤트 기반 비동기 구조로 만든다. 추가 비용 0원.

## 2. 실제 프로젝트 분석 결과와 요구사항 조정

| 요구사항의 가정 | 실제 | 조정 |
|---|---|---|
| 기존 알림 기능(테이블·생성·스케줄러·조회·설정) 재사용 | **없음.** 헤더 벨은 `알림 (준비 중)` 비활성. 뽀모도로만 브라우저 Notification 사용 | 최소 알림 본체를 새로 만든다(알림 테이블, 벨 목록·읽음, 설정). 이것이 "웹 알림 채널"이고 푸시는 그 위에 추가 채널 |
| 기존 알림 유형 대상 | 유형 없음. 마감 날짜(시각 없음) 데이터만 있음 | 사용자 결정 **A: 매일 아침 요약 1건**(`DAILY_SUMMARY`). 구조는 유형 추가가 쉬운 형태 |
| Kafka 재사용 | dev/prd 각 서버 `/opt/seulgae-lab/infra/kafka`: Kafka 4.4 KRaft 단일 브로커, `lab-infra` 네트워크 `kafka:29092`, **SASL_SSL SCRAM-SHA-512**, **ACL 기본 거부**, **토픽 자동 생성 꺼짐** | 오디세이 전용 SCRAM 계정·ACL·토픽·CA 인증서를 관리자가 준비(가이드 제공). 앱은 설정이 없으면 Kafka 기능을 끈 채로 정상 동작 |
| PWA·Service Worker | manifest 있음, SW는 `/pomodoro` 범위 전용 | 앱 전체 SW(`/sw.js`, 범위 `/`)로 합치고 FCM 수신 + 뽀모도로 클릭 처리 포함 |
| 24시간 서버 | 서버를 상시 켜 두지 않음 | 요약은 "당일·22시 전"에만 보충 발송, 지난 날짜는 보내지 않음. Outbox는 서버가 켜지면 남은 이벤트를 발행 |
| 개발·운영 격리 | dev·prd 서버가 Kafka·DB를 각자 가짐 | Firebase 프로젝트도 dev/prd 분리. 토큰·이벤트가 섞일 수 없음 |

## 3. 목표 / 비목표 / 실패 기준

**목표**: 아침 요약 알림 생성 → 벨 목록 표시 + 모바일 푸시, 사용자 설정(푸시 ON/OFF·요약 시각·기기 등록/해제·테스트 알림), Transactional Outbox, Kafka 발행/소비, 재시도·DLT, 기기별 발송 이력과 중복 방지, 무효 토큰 정리, 알림 클릭 시 앱 내부 경로 이동, 학습용 문서와 사용자 가이드.

**비목표**: 카카오 알림톡·SMS·메신저, 네이티브 앱, 유료 서비스, Debezium/Kafka Connect, Redis, Firebase Auth/DB, iOS 보장(iOS는 홈 화면 설치 웹앱에서만 일부 지원), 별도 마이크로서비스.

**실패 기준**: Kafka·FCM 장애로 알림 저장·벨 조회가 실패하는 것 / 같은 알림이 같은 기기에 여러 번 표시되는 것(최소화 목표) / 개발 알림이 운영 기기로 가는 것 / Firebase·Kafka 비밀값이 Git·로그·Kafka 메시지에 남는 것 / 알림 클릭으로 외부 URL 이동.

## 4. 데이터 (Flyway V15)

| 테이블 | 주요 컬럼 | 제약 |
|---|---|---|
| `tb_odsy_notification` | notification_id, member_id, type, title(100), body(500), link_path(200), dedup_key(100), read_at, created_at | unique(member_id, dedup_key) — 하루 한 건 등 멱등 생성 |
| `tb_odsy_notification_setting` | member_id(PK), push_enabled(기본 true), daily_summary_enabled(기본 true), daily_summary_time(기본 08:00) | |
| `tb_odsy_push_device` | push_device_id, member_id, token(512, unique), platform(20), user_agent(300), enabled, last_seen_at | 토큰은 한 회원에만 속함(다른 회원이 같은 토큰 등록 시 소유 이전) |
| `tb_odsy_outbox_event` | outbox_event_id, event_id(uuid unique), aggregate_type, aggregate_id, event_type, payload(jsonb), status(PENDING/PUBLISHED/FAILED), retry_count, next_retry_at, last_error(500), created_at, published_at | ix(status, next_retry_at) |
| `tb_odsy_push_delivery` | push_delivery_id, notification_id, push_device_id, status(SENT/FAILED/SKIPPED), fcm_message_id, error_code, attempts, updated_at | unique(notification_id, push_device_id) — 이미 SENT면 재발송 안 함 |

## 5. 처리 흐름

1. `DailySummaryScheduler`(10분 간격, `odyssey.notification.scheduler.enabled`) → 오늘 요약 시각이 지났고 22시 전이며 아직 요약이 없는 회원 → 요약 계산(오늘 마감·기한 지난 할 일, 3일 내 마감 개발 과제, 3일 내 마감 관심/지원 완료 지원 현황) → 하나도 없으면 생략.
2. `NotificationService.create(...)` 한 트랜잭션: 알림 저장 + (회원 push_enabled면) Outbox `NOTIFICATION_PUSH_REQUESTED` 저장. dedup_key 충돌이면 아무것도 하지 않음.
3. `OutboxPublisher`(수 초 간격, Kafka 켜짐일 때만) → PENDING이고 next_retry_at 지난 이벤트를 최대 50건 → `KafkaTemplate.send(topic, key=memberId, payload).get(timeout)` → 성공 시 PUBLISHED, 실패 시 retry_count+1·지수 backoff(최대 1시간), 10회 넘으면 FAILED. PUBLISHED 7일 지난 것 정리.
4. `PushRequestedConsumer`(group `odyssey-push`) → 형식 검증(잘못되면 재시도 없이 DLT) → 알림 조회(없으면 생략) → 설정 OFF면 생략 → 활성 기기 조회 → 기기마다 delivery가 SENT면 건너뜀 → FCM 발송 → SENT/FAILED 기록, 무효 토큰이면 기기 비활성화 → 일시 오류가 하나라도 있으면 예외(재시도). Spring Kafka `DefaultErrorHandler` + `ExponentialBackOff`(3회) + `DeadLetterPublishingRecoverer` → `notification.push.dlt`.
5. FCM 메시지: **data 전용**(notificationId, title, body, link, sentAt) + webpush 헤더(TTL 1일, urgency high). SW가 `showNotification(title, {body, icon, badge, tag: 'odsy-'+notificationId, data:{link}})` — 같은 tag로 중복 표시 방지. 포그라운드에서도 SW 표시로 통일(포그라운드 onMessage에서 별도 표시 안 함).
6. 클릭: `notificationclick` → link가 `/`로 시작하는 내부 경로만 허용(아니면 `/`) → 기존 창 focus+navigate 또는 openWindow. 수신은 읽음으로 치지 않음.

## 6. Kafka 메시지

토픽: `notification.push.requested`, `notification.push.dlt` (재시도 토픽 대신 소비자 내 backoff). 키: memberId.
```json
{"eventId":"uuid","eventVersion":1,"eventType":"NOTIFICATION_PUSH_REQUESTED","notificationId":1001,"memberId":1,"notificationType":"DAILY_SUMMARY","occurredAt":"2026-11-30T08:00:00+09:00"}
```
토큰·제목·내용 등 개인정보는 넣지 않는다(소비자가 DB에서 조회).

## 7. 설정·비밀값

| 키 | 로컬 | 운영 |
|---|---|---|
| `odyssey.push.kafka.enabled` | false | true |
| `spring.kafka.bootstrap-servers` | — | `kafka:29092` |
| Kafka SCRAM 사용자/비밀번호 | — | 사용자 env, 비밀번호 Docker secret `KAFKA_PASSWORD` |
| Kafka CA | — | 읽기 전용 마운트 `/etc/odyssey/kafka-ca.crt` |
| `odyssey.push.fcm.credentials-file` | 비어 있음(FCM 끔) | Docker secret `/run/secrets/firebase-service-account.json` |
| 프론트 Firebase 웹 설정·VAPID 공개키 | `.env.local` (공개값) | 빌드 인자 `VITE_FIREBASE_*` |

공개 웹 설정·VAPID 공개키는 비밀이 아니지만 저장소에는 예시만 둔다. 서비스 계정 키는 절대 커밋하지 않는다.

## 8. API

| 메서드 | 경로 | 설명 |
|---|---|---|
| GET | `/api/v1/notifications?page=` | 내 알림 목록 + 안 읽은 수 |
| PATCH | `/api/v1/notifications/{id}/read` | 읽음 |
| PATCH | `/api/v1/notifications/read-all` | 모두 읽음 |
| GET/PUT | `/api/v1/notification-settings` | 푸시 ON/OFF·요약 ON/OFF·요약 시각 |
| POST | `/api/v1/push-devices` | 이 기기 토큰 등록·갱신 (본인) |
| DELETE | `/api/v1/push-devices?token=` | 이 기기 해제 (본인 것만) |
| POST | `/api/v1/notifications/test` | 테스트 알림 생성(같은 경로로 푸시) |
| GET | `/api/v1/push/config` | 서버의 푸시 사용 가능 여부(FCM·Kafka 켜짐) |

로그아웃 시 프론트가 이 기기 토큰을 먼저 해제한다.

## 9. 테스트

- 단위: 요약 문구 계산, 내부 경로 검증, backoff 계산, FCM 오류 분류
- DB(`@Tag("db")`): 알림 멱등 생성(dedup), 설정 OFF 시 Outbox 생략, 스케줄러 시각·22시·지난 날 규칙, 기기 등록·소유 이전·본인만 해제, Outbox 발행 성공/실패 상태 전이, 소비자 기기별 발송·중복 건너뜀·무효 토큰 비활성화·설정 OFF 생략
- Kafka: `spring-kafka-test` 내장 브로커(Docker 불필요)로 발행 → 소비 → (가짜 FCM 발송기) → DLT 이동
- 수동(사용자): 실제 안드로이드 수신·잠금 화면·앱 종료 상태·클릭 이동·권한 거부. 실행하지 않은 항목은 성공으로 적지 않는다.

## 10. 단계

1. 알림 본체·설정·아침 요약(Kafka·FCM 없이 벨로 확인 가능)
2. Outbox·기기 토큰·FCM 발송기(+가짜 발송기로 테스트)
3. Kafka Producer/Consumer/DLT(내장 Kafka 테스트), 기능 스위치
4. 프론트: 벨 목록, 알림 설정, 앱 SW, Firebase 웹 메시징, 클릭 이동
5. 배포 설정(compose·env 예시), 사용자 가이드(Firebase·Kafka 관리자·안드로이드 검증), 학습 문서
