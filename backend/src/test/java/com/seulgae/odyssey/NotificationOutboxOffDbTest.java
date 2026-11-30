package com.seulgae.odyssey;

import static org.assertj.core.api.Assertions.assertThat;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.notification.entity.NotificationType;
import com.seulgae.odyssey.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

/**
 * Kafka 가 꺼져 있으면 Outbox 를 쌓지 않는다. (나중에 켰을 때 오래된 푸시가 한꺼번에 가지 않도록)
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.notification.service.impl.NotificationServiceImpl
 */
@TestPropertySource(properties = "odyssey.push.outbox.enabled=false")
class NotificationOutboxOffDbTest extends DbTestBase {

    @Autowired
    private NotificationService notificationService;

    @Test
    void kafkaOffSkipsOutboxButKeepsNotification() {
        LoginMember me = signup("noti_off1");

        notificationService.create(me.memberId(), NotificationType.TEST, "TEST:off", "제목", "내용", "/");

        assertThat(count("SELECT count(*) FROM tb_odsy_notification WHERE member_id = ?", me.memberId())).isEqualTo(1);
        assertThat(count("SELECT count(*) FROM tb_odsy_outbox_event WHERE message_key = ?",
                String.valueOf(me.memberId()))).isZero();
    }
}
