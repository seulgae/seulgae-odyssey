# 모바일 시스템 푸시 알림 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox (`- [ ]`) syntax.

**Goal:** 아침 요약 알림을 만들어 벨 목록에 보이고, Outbox → Kafka → FCM으로 안드로이드 시스템 알림까지 보낸다.

**Architecture:** 새 도메인 `notification`(알림·설정·스케줄러), `push`(기기·Outbox·Kafka·FCM). Kafka·FCM은 설정 스위치로 켜고 끄며, 꺼져 있어도 알림 저장·조회는 정상.

**Tech Stack:** Spring Boot 4.1 / Spring Kafka / spring-kafka-test(EmbeddedKafka) / firebase-admin / Flyway V10, React 19 / firebase(web) / Service Worker

**Spec:** `docs/superpowers/specs/2026-11-30-mobile-push-design.md`

## Global Constraints

- 패키지 `com.seulgae.odyssey.{notification,push}.{controller,dto,entity,repository,service,service.impl}` (+ `push.kafka`, `push.fcm`), DTO record `*DTO`, Javadoc 규칙, `gradlew javadoc` 통과.
- V10 하나(`V10__create_notification_push.sql`), 테이블·제약 `tb_odsy_*`, `fk/ux/ix/ck_odsy_*`, 한국어 COMMENT.
- 시간대 Asia/Seoul. 요약 보충 발송 마감 22:00, 스케줄 간격 10분, Outbox 폴링 5초·배치 50·최대 10회·backoff 30초×2^n(최대 1시간)·PUBLISHED 7일 후 삭제.
- 토픽 `notification.push.requested`, `notification.push.dlt`, 그룹 `odyssey-push`, 키 memberId, 소비자 재시도 3회(1s→2s→4s).
- 기능 스위치 기본값 false: `odyssey.push.kafka.enabled`, `odyssey.notification.scheduler.enabled`; FCM은 `odyssey.push.fcm.credentials-file`이 있을 때만.
- Kafka 메시지에 토큰·제목·내용 금지. 비밀값 커밋·로그 금지. 알림 link는 `/`로 시작하는 내부 경로만.

## Review Focus

1. Kafka 브로커 다운 중 알림 생성 → 저장·조회 성공, Outbox PENDING 유지 → `OutboxPublisherTest.brokerFailureKeepsPendingWithBackoff`
2. 같은 이벤트 두 번 소비 → 같은 기기에 FCM 1회 → `PushConsumerDbTest.duplicateEventSkipsSentDevices`
3. 기기 2대 중 1대 무효 토큰 → 다른 기기 성공 기록, 무효 기기 비활성화, 재시도 안 함 → `PushConsumerDbTest.invalidTokenDisablesDeviceWithoutRetry`
4. 서버가 22시 이후 켜짐·전날 요약 미발송 → 요약 만들지 않음 → `DailySummaryDbTest.noCatchUpAfterCutoffOrPastDays`
5. 다른 회원 토큰 해제·알림 읽음 시도 → 404, 변경 없음 → `NotificationApiDbTest.cannotTouchOthers`

---

### Task 1: 알림 본체·설정·아침 요약
- Files: V10, `notification/**`, `push/entity/OutboxEvent`(+repo, 이 Task에서 저장만)
- Produces: `NotificationService.create(Long memberId, NotificationType type, String dedupKey, String title, String body, String linkPath)` → `Optional<NotificationViewDTO>`(중복이면 empty); 같은 트랜잭션에서 push_enabled면 `OutboxEventRepository.save(OutboxEvent.pushRequested(...))`. `DailySummaryService.runFor(LocalDateTime now)`; `DailySummaryScheduler`. API: 목록·읽음·모두 읽음·설정 GET/PUT·테스트 알림.
- Tests (DB): `createIsIdempotentByDedupKey`, `pushDisabledSkipsOutbox`, `dailySummaryCountsAndSkipsEmpty`, `noCatchUpAfterCutoffOrPastDays`, `settingsRoundTrip`, `cannotTouchOthers`(읽음 부분). Unit: `DailySummaryTextTest`.
- Commit: `feat(notification): 알림 본체·설정·아침 요약`

### Task 2: 기기 토큰·FCM 발송기·Outbox 발행기
- Files: `push/entity/{PushDevice,PushDelivery}`, `push/fcm/{PushSender,FcmPushSender,PushSendResult}`, `push/service/{PushDeviceService,PushDispatchService,OutboxPublisher}`, API `push-devices`, `push/config`
- Produces: `interface PushSender { boolean available(); PushSendResult send(String token, PushMessage m); }` (결과: SENT(messageId) / INVALID_TOKEN / RETRYABLE(code) / PERMANENT(code)); `PushDispatchService.dispatch(long notificationId)` → `DispatchOutcome`(retryable 여부); `OutboxPublisher.publishDue()`.
- Tests: Unit `FcmErrorClassifierTest`, `OutboxBackoffTest`; DB `deviceRegisterTransfersOwnership`, `cannotTouchOthers`(기기 부분), `duplicateEventSkipsSentDevices`, `invalidTokenDisablesDeviceWithoutRetry`, `settingOffSkipsDispatch`; `OutboxPublisherTest.brokerFailureKeepsPendingWithBackoff`(가짜 발행 함수).
- Commit: `feat(push): 기기 토큰·FCM 발송·Outbox 발행`

### Task 3: Kafka Producer·Consumer·DLT
- Files: `push/kafka/{PushKafkaConfig,PushRequestedEvent,PushRequestedConsumer,KafkaOutboxSender}`, `application.yml`/`application-prod.yml`, `build.gradle`
- Tests: `PushKafkaFlowTest`(EmbeddedKafka): 발행 → 소비 → 가짜 PushSender 호출, 잘못된 메시지 → DLT, 일시 오류 3회 후 DLT.
- Commit: `feat(push): Kafka 발행·소비·DLT`

### Task 4: 프론트
- Files: `frontend/public/sw.js`(FCM+클릭, 뽀모도로 통합), `src/features/notification/{NotificationBell,NotificationSettingsDialog,pushClient}.js(x)`, `AppLayout`, `UserMenu`, `PomodoroPage`(SW 경로), `.env.example`
- Verify: lint·build, 브라우저에서 벨 목록·읽음·설정·권한 거부 시 안내.
- Commit: `feat(frontend): 알림 벨·설정·푸시 등록`

### Task 5: 배포 설정·가이드·문서
- Files: `deploy/prd/compose.yaml`(secret·CA 마운트·env), `production.env.example`, `docs/guides/mobile-push-setup.md`(Firebase·Kafka 관리자·안드로이드 검증), `docs/learning/kafka-fcm-push.md`, 작업 기록.
- Commit: `docs(push): 설정 가이드와 학습 문서`
