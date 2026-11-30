package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.notification.entity.NotificationType;
import com.seulgae.odyssey.notification.service.DailySummaryService;
import com.seulgae.odyssey.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.JsonNode;

/**
 * 알림 본체·설정·아침 요약을 실제 DB로 확인한다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.notification.service.NotificationService
 */
class NotificationDbTest extends DbTestBase {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private DailySummaryService dailySummaryService;

    private static final LocalDate DAY = LocalDate.of(2026, 11, 30);

    private long outboxFor(LoginMember me) {
        return count("SELECT count(*) FROM tb_odsy_outbox_event WHERE message_key = ?", String.valueOf(me.memberId()));
    }

    private long notificationsFor(LoginMember me, String type) {
        return count("SELECT count(*) FROM tb_odsy_notification WHERE member_id = ? AND type = ?", me.memberId(), type);
    }

    @Test
    void createIsIdempotentByDedupKey() {
        LoginMember me = signup("noti_a1");

        var first = notificationService.create(me.memberId(), NotificationType.TEST, "TEST:1", "제목", "내용", "/todos");
        var second = notificationService.create(me.memberId(), NotificationType.TEST, "TEST:1", "제목", "내용", "/todos");

        assertThat(first).isPresent();
        assertThat(second).isEmpty();
        assertThat(notificationsFor(me, "TEST")).isEqualTo(1);
        assertThat(outboxFor(me)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT payload::text FROM tb_odsy_outbox_event WHERE message_key = ?",
                String.class, String.valueOf(me.memberId())))
                .contains("NOTIFICATION_PUSH_REQUESTED")
                .doesNotContain("제목").doesNotContain("내용");
    }

    @Test
    void pushDisabledSkipsOutbox() {
        LoginMember me = signup("noti_a2");
        assertThat(send("PUT", "/api/v1/notification-settings", me,
                "{\"pushEnabled\":false,\"dailySummaryEnabled\":true,\"dailySummaryTime\":\"08:00\"}")).hasStatusOk();

        notificationService.create(me.memberId(), NotificationType.TEST, "TEST:2", "제목", "내용", "/");

        assertThat(notificationsFor(me, "TEST")).isEqualTo(1);
        assertThat(outboxFor(me)).isZero();
    }

    @Test
    void settingsRoundTrip() {
        LoginMember me = signup("noti_a3");

        JsonNode defaults = json(get("/api/v1/notification-settings", me));
        MvcTestResult saved = send("PUT", "/api/v1/notification-settings", me,
                "{\"pushEnabled\":true,\"dailySummaryEnabled\":false,\"dailySummaryTime\":\"07:30\"}");

        assertThat(defaults.get("pushEnabled").asBoolean()).isTrue();
        assertThat(defaults.get("dailySummaryTime").asString()).isEqualTo("08:00");
        assertThat(json(saved).get("dailySummaryEnabled").asBoolean()).isFalse();
        assertThat(json(get("/api/v1/notification-settings", me)).get("dailySummaryTime").asString()).isEqualTo("07:30");
    }

    @Test
    void summaryTimeAfterCutoffRejected() {
        LoginMember me = signup("noti_a4");

        assertThat(send("PUT", "/api/v1/notification-settings", me,
                "{\"pushEnabled\":true,\"dailySummaryEnabled\":true,\"dailySummaryTime\":\"22:30\"}")).hasStatus(400);
        assertThat(send("PUT", "/api/v1/notification-settings", me,
                "{\"pushEnabled\":true,\"dailySummaryEnabled\":true,\"dailySummaryTime\":\"21:50\"}")).hasStatusOk();
    }

    @Test
    void dailySummaryCountsAndSkipsEmpty() {
        LoginMember busy = signup("noti_b1");
        LoginMember idle = signup("noti_b2");
        jdbc.update("INSERT INTO tb_odsy_todo (member_id, title, due_date) VALUES (?, '오늘 할 일', ?)", busy.memberId(), DAY);
        jdbc.update("INSERT INTO tb_odsy_todo (member_id, title, due_date) VALUES (?, '지난 할 일', ?)", busy.memberId(), DAY.minusDays(2));
        jdbc.update("INSERT INTO tb_odsy_todo (member_id, title, due_date, completed) VALUES (?, '끝난 일', ?, true)",
                busy.memberId(), DAY);

        dailySummaryService.runFor(LocalDateTime.of(DAY, LocalTime.of(9, 0)));

        String body = jdbc.queryForObject("SELECT body FROM tb_odsy_notification WHERE member_id = ? AND type = 'DAILY_SUMMARY'",
                String.class, busy.memberId());
        assertThat(body).isEqualTo("오늘 마감 할 일 1개 · 기한 지난 할 일 1개");
        assertThat(notificationsFor(idle, "DAILY_SUMMARY")).isZero();

        dailySummaryService.runFor(LocalDateTime.of(DAY, LocalTime.of(9, 10)));
        assertThat(notificationsFor(busy, "DAILY_SUMMARY")).isEqualTo(1);
    }

    @Test
    void noCatchUpAfterCutoffOrBeforeTime() {
        LoginMember me = signup("noti_b3");
        jdbc.update("INSERT INTO tb_odsy_todo (member_id, title, due_date) VALUES (?, '할 일', ?)", me.memberId(), DAY);

        dailySummaryService.runFor(LocalDateTime.of(DAY, LocalTime.of(7, 50)));
        dailySummaryService.runFor(LocalDateTime.of(DAY, LocalTime.of(22, 10)));
        assertThat(notificationsFor(me, "DAILY_SUMMARY")).isZero();

        send("PUT", "/api/v1/notification-settings", me,
                "{\"pushEnabled\":true,\"dailySummaryEnabled\":false,\"dailySummaryTime\":\"08:00\"}");
        dailySummaryService.runFor(LocalDateTime.of(DAY, LocalTime.of(9, 0)));
        assertThat(notificationsFor(me, "DAILY_SUMMARY")).isZero();
    }

    @Test
    void listReadAndTestNotification() {
        LoginMember me = signup("noti_c1");

        assertThat(send("POST", "/api/v1/notifications/test", me, null)).hasStatus(201);
        JsonNode page = json(get("/api/v1/notifications", me));
        long id = page.get("items").get(0).get("id").asLong();

        assertThat(page.get("unreadCount").asInt()).isEqualTo(1);
        assertThat(page.get("items").get(0).get("type").asString()).isEqualTo("TEST");
        assertThat(send("PATCH", "/api/v1/notifications/" + id + "/read", me, null)).hasStatus(204);
        assertThat(json(get("/api/v1/notifications", me)).get("unreadCount").asInt()).isZero();
    }

    @Test
    void cannotTouchOthers() {
        LoginMember owner = signup("noti_c2");
        LoginMember other = signup("noti_c3");
        send("POST", "/api/v1/notifications/test", owner, null);
        long id = json(get("/api/v1/notifications", owner)).get("items").get(0).get("id").asLong();

        assertThat(send("PATCH", "/api/v1/notifications/" + id + "/read", other, null)).hasStatus(404);
        assertThat(json(get("/api/v1/notifications", other)).get("items").size()).isZero();
        assertThat(send("PATCH", "/api/v1/notifications/read-all", other, null)).hasStatus(204);
        assertThat(json(get("/api/v1/notifications", owner)).get("unreadCount").asInt()).isEqualTo(1);
    }
}
