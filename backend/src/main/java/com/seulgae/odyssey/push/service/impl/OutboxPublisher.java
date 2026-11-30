package com.seulgae.odyssey.push.service.impl;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import com.seulgae.odyssey.push.entity.OutboxEvent;
import com.seulgae.odyssey.push.entity.OutboxStatus;
import com.seulgae.odyssey.push.repository.OutboxEventRepository;
import com.seulgae.odyssey.push.service.OutboxSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Polling Publisher: 발행할 차례인 Outbox 이벤트를 읽어 브로커로 보내고 상태를 바꾼다.
 * 브로커 응답을 받은 뒤에만 PUBLISHED 로 바꾸므로, 장애 중에는 PENDING 으로 남아 있다가 나중에 다시 보낸다.
 * 보내는 쪽(OutboxSender)이 없으면(Kafka 꺼짐) 아무것도 하지 않는다. 한 건이라도 실패하면 이번 주기는 멈춘다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.entity.OutboxEvent
 */
@Component
public class OutboxPublisher {

    /** 한 번에 보낼 최대 이벤트 수 */
    public static final int BATCH = 50;
    /** 발행 완료 이벤트 보관 일수 */
    public static final int KEEP_DAYS = 7;

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxEventRepository repository;
    private final ObjectProvider<OutboxSender> sender;

    public OutboxPublisher(OutboxEventRepository repository, ObjectProvider<OutboxSender> sender) {
        this.repository = repository;
        this.sender = sender;
    }

    /**
     * 발행할 차례인 이벤트를 보낸다.
     *
     * @param now (OffsetDateTime) 기준 시각
     * @return 보낸 수
     */
    @Transactional
    public int publishDue(OffsetDateTime now) {
        OutboxSender out = Optional.ofNullable(sender.getIfAvailable()).orElse(null);
        if (out == null) {
            return 0;
        }
        List<OutboxEvent> due = repository.findDue(OutboxStatus.PENDING, now, PageRequest.of(0, BATCH));
        int published = 0;
        for (OutboxEvent event : due) {
            try {
                out.send(event.getMessageKey(), event.getPayload());
                event.markPublished(now);
                published++;
            } catch (RuntimeException e) {
                // 오류 메시지에 접속 정보가 섞일 수 있어 예외 종류만 남긴다
                event.markFailed(e.getClass().getSimpleName(), now);
                if (event.getStatus() == OutboxStatus.FAILED) {
                    log.warn("Outbox 이벤트 {} 발행을 {}회 실패해 중단합니다.", event.getEventId(), event.getRetryCount());
                }
                // 브로커 장애일 가능성이 크므로 남은 이벤트는 다음 주기로 미룬다 (스케줄러·DB 연결을 오래 잡지 않게)
                break;
            }
        }
        return published;
    }

    /**
     * 보관 기간이 지난 발행 완료 이벤트를 지운다.
     *
     * @param now (OffsetDateTime) 기준 시각
     * @return 지운 수
     */
    @Transactional
    public int cleanUp(OffsetDateTime now) {
        return repository.deletePublishedBefore(now.minusDays(KEEP_DAYS));
    }
}
