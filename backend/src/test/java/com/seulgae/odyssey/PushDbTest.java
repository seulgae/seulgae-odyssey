package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.notification.entity.NotificationType;
import com.seulgae.odyssey.notification.service.NotificationService;
import com.seulgae.odyssey.push.entity.OutboxEvent;
import com.seulgae.odyssey.push.entity.OutboxStatus;
import com.seulgae.odyssey.push.fcm.PushMessage;
import com.seulgae.odyssey.push.fcm.PushSendResult;
import com.seulgae.odyssey.push.fcm.PushSender;
import com.seulgae.odyssey.push.repository.OutboxEventRepository;
import com.seulgae.odyssey.push.service.OutboxSender;
import com.seulgae.odyssey.push.service.PushDispatchService;
import com.seulgae.odyssey.push.service.PushDispatchService.DispatchOutcome;
import com.seulgae.odyssey.push.service.impl.OutboxPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

/**
 * 기기 토큰 관리, 기기별 발송(중복 건너뜀·무효 토큰·재시도), Outbox 발행 상태 전이를 실제 DB로 확인한다.
 * FCM·Kafka 대신 가짜 발송기를 쓴다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.service.PushDispatchService
 */
@Import(PushDbTest.Fakes.class)
class PushDbTest extends DbTestBase {

    /** 가짜 FCM: 토큰별 결과를 정해 두고 호출을 기록한다 */
    static class FakeSender implements PushSender {
        final List<String> calls = new ArrayList<>();
        final Map<String, PushSendResult> results = new HashMap<>();

        @Override
        public boolean available() {
            return true;
        }

        @Override
        public PushSendResult send(String token, PushMessage message) {
            calls.add(token);
            return results.getOrDefault(token, PushSendResult.sent("msg-" + token));
        }
    }

    /** 가짜 Kafka 발행: fail 이 true 면 브로커 장애처럼 예외 */
    static class FakeOutboxSender implements OutboxSender {
        boolean fail;
        final List<String> sent = new ArrayList<>();

        @Override
        public void send(String key, String payload) {
            if (fail) {
                throw new IllegalStateException("broker down");
            }
            sent.add(key);
        }
    }

    @TestConfiguration
    static class Fakes {
        @Bean
        @Primary
        FakeSender fakePushSender() {
            return new FakeSender();
        }

        @Bean
        @Primary
        FakeOutboxSender fakeOutboxSender() {
            return new FakeOutboxSender();
        }
    }

    @Autowired
    private FakeSender sender;

    @Autowired
    private FakeOutboxSender outboxSender;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private PushDispatchService dispatchService;

    @Autowired
    private OutboxPublisher publisher;

    @Autowired
    private OutboxEventRepository outboxRepository;

    @BeforeEach
    void reset() {
        sender.calls.clear();
        sender.results.clear();
        outboxSender.fail = false;
        outboxSender.sent.clear();
    }

    private void register(LoginMember me, String token) {
        assertThat(send("POST", "/api/v1/push-devices", me,
                "{\"token\":\"" + token + "\",\"platform\":\"android\"}")).hasStatus(204);
    }

    // 개발 DB 에 남아 있는 다른 PENDING 이벤트가 먼저 처리되지 않게 미룬다 (테스트 트랜잭션이라 롤백됨)
    private void onlyMineDue(LoginMember me) {
        count("SELECT 1");
        jdbc.update("UPDATE tb_odsy_outbox_event SET next_retry_at = now() + interval '1 day' "
                + "WHERE status = 'PENDING' AND message_key <> ?", String.valueOf(me.memberId()));
        entityManager.clear();
    }

    private long notify(LoginMember me, String key) {
        return notificationService.create(me.memberId(), NotificationType.TEST, key, "제목", "내용", "/todos")
                .orElseThrow().id();
    }

    @Test
    void deviceRegisterTransfersOwnership() {
        LoginMember a = signup("push_a1");
        LoginMember b = signup("push_a2");

        register(a, "tok-shared-1");
        register(b, "tok-shared-1");

        assertThat(count("SELECT member_id FROM tb_odsy_push_device WHERE token = 'tok-shared-1'")).isEqualTo(b.memberId());
        assertThat(count("SELECT count(*) FROM tb_odsy_push_device WHERE member_id = ?", a.memberId())).isZero();
    }

    @Test
    void cannotUnregisterOthers() {
        LoginMember a = signup("push_a3");
        LoginMember b = signup("push_a4");
        register(a, "tok-a3");

        assertThat(send("DELETE", "/api/v1/push-devices?token=tok-a3", b, null)).hasStatus(404);
        assertThat(send("DELETE", "/api/v1/push-devices?token=tok-a3", a, null)).hasStatus(204);
        assertThat(count("SELECT count(*) FROM tb_odsy_push_device WHERE token = 'tok-a3' AND enabled")).isZero();
    }

    @Test
    void duplicateEventSkipsSentDevices() {
        LoginMember me = signup("push_b1");
        register(me, "tok-b1-x");
        register(me, "tok-b1-y");
        long id = notify(me, "K1");

        assertThat(dispatchService.dispatch(id)).isEqualTo(DispatchOutcome.COMPLETED);
        assertThat(dispatchService.dispatch(id)).isEqualTo(DispatchOutcome.COMPLETED);

        assertThat(sender.calls).containsExactlyInAnyOrder("tok-b1-x", "tok-b1-y");
        assertThat(count("SELECT count(*) FROM tb_odsy_push_delivery WHERE notification_id = ? AND status = 'SENT'", id))
                .isEqualTo(2);
    }

    @Test
    void invalidTokenDisablesDeviceWithoutRetry() {
        LoginMember me = signup("push_b2");
        register(me, "tok-b2-ok");
        register(me, "tok-b2-dead");
        sender.results.put("tok-b2-dead", PushSendResult.of(PushSendResult.Outcome.INVALID_TOKEN, "UNREGISTERED"));
        long id = notify(me, "K2");

        assertThat(dispatchService.dispatch(id)).isEqualTo(DispatchOutcome.COMPLETED);

        assertThat(count("SELECT count(*) FROM tb_odsy_push_device WHERE token = 'tok-b2-dead' AND enabled")).isZero();
        assertThat(count("SELECT count(*) FROM tb_odsy_push_delivery WHERE notification_id = ? AND status = 'INVALID'", id))
                .isEqualTo(1);
    }

    @Test
    void retryableFailureRetriesOnlyFailedDevice() {
        LoginMember me = signup("push_b3");
        register(me, "tok-b3-ok");
        register(me, "tok-b3-flaky");
        sender.results.put("tok-b3-flaky", PushSendResult.of(PushSendResult.Outcome.RETRYABLE, "UNAVAILABLE"));
        long id = notify(me, "K3");

        assertThat(dispatchService.dispatch(id)).isEqualTo(DispatchOutcome.RETRY);
        sender.results.clear();
        assertThat(dispatchService.dispatch(id)).isEqualTo(DispatchOutcome.COMPLETED);

        assertThat(sender.calls).containsExactly("tok-b3-ok", "tok-b3-flaky", "tok-b3-flaky");
    }

    @Test
    void settingOffSkipsDispatch() {
        LoginMember me = signup("push_b4");
        register(me, "tok-b4");
        long id = notify(me, "K4");
        send("PUT", "/api/v1/notification-settings", me,
                "{\"pushEnabled\":false,\"dailySummaryEnabled\":true,\"dailySummaryTime\":\"08:00\"}");

        assertThat(dispatchService.dispatch(id)).isEqualTo(DispatchOutcome.SKIPPED);
        assertThat(sender.calls).isEmpty();
    }

    @Test
    void brokerFailureKeepsPendingWithBackoff() {
        LoginMember me = signup("push_c1");
        notify(me, "K5");
        onlyMineDue(me);
        outboxSender.fail = true;

        publisher.publishDue(OffsetDateTime.now());

        OutboxEvent event = outboxRepository.findAll().stream()
                .filter(e -> e.getMessageKey().equals(String.valueOf(me.memberId()))).findFirst().orElseThrow();
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(event.getRetryCount()).isEqualTo(1);
        assertThat(event.getNextRetryAt()).isAfter(OffsetDateTime.now().plusSeconds(20));
        assertThat(event.getLastError()).isEqualTo("IllegalStateException");
    }

    @Test
    void brokerFailureStopsBatch() {
        LoginMember me = signup("push_c3");
        notify(me, "K7");
        notify(me, "K8");
        onlyMineDue(me);
        outboxSender.fail = true;

        publisher.publishDue(OffsetDateTime.now());

        List<OutboxEvent> mine = outboxRepository.findAll().stream()
                .filter(e -> e.getMessageKey().equals(String.valueOf(me.memberId()))).toList();
        assertThat(mine).hasSize(2);
        assertThat(mine.stream().mapToInt(OutboxEvent::getRetryCount).sum())
                .as("첫 실패에서 멈추므로 시도는 한 번").isEqualTo(1);
    }

    @Test
    void staleNotificationIsNotPushed() {
        LoginMember me = signup("push_c4");
        register(me, "tok-c4");
        long summary = notificationService.create(me.memberId(), NotificationType.DAILY_SUMMARY, "DAILY_SUMMARY:old",
                "요약", "내용", "/todos").orElseThrow().id();
        long test = notify(me, "K9");
        count("SELECT 1");
        jdbc.update("UPDATE tb_odsy_notification SET created_at = now() - interval '2 days' WHERE notification_id = ?", summary);
        jdbc.update("UPDATE tb_odsy_notification SET created_at = now() - interval '7 hours' WHERE notification_id = ?", test);
        entityManager.clear();

        assertThat(dispatchService.dispatch(summary)).isEqualTo(DispatchOutcome.SKIPPED);
        assertThat(dispatchService.dispatch(test)).isEqualTo(DispatchOutcome.SKIPPED);
        assertThat(sender.calls).isEmpty();
    }

    @Test
    void publishMarksPublished() {
        LoginMember me = signup("push_c2");
        notify(me, "K6");
        onlyMineDue(me);

        publisher.publishDue(OffsetDateTime.now());

        assertThat(outboxSender.sent).contains(String.valueOf(me.memberId()));
        assertThat(count("SELECT count(*) FROM tb_odsy_outbox_event WHERE message_key = ? AND status = 'PUBLISHED'",
                String.valueOf(me.memberId()))).isEqualTo(1);
    }
}
