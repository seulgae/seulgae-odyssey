package com.seulgae.odyssey.notification.service.impl;

import java.time.LocalDateTime;
import java.time.ZoneId;

import com.seulgae.odyssey.notification.service.DailySummaryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 10분마다 아침 요약을 만들 회원이 있는지 확인한다.
 * odyssey.notification.scheduler.enabled=true 일 때만 동작한다. (테스트·로컬에서는 꺼 둔다)
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.notification.service.DailySummaryService
 */
@Component
@ConditionalOnProperty(name = "odyssey.notification.scheduler.enabled", havingValue = "true")
public class DailySummaryScheduler {

    private static final Logger log = LoggerFactory.getLogger(DailySummaryScheduler.class);
    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

    private final DailySummaryService dailySummaryService;

    public DailySummaryScheduler(DailySummaryService dailySummaryService) {
        this.dailySummaryService = dailySummaryService;
    }

    /**
     * 아침 요약 생성. 실패해도 다음 주기에 다시 시도한다.
     */
    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT10M")
    public void run() {
        try {
            int created = dailySummaryService.runFor(LocalDateTime.now(KOREA));
            if (created > 0) {
                log.info("아침 요약 알림 {}건 생성", created);
            }
        } catch (RuntimeException e) {
            log.warn("아침 요약 생성 실패: {}", e.getClass().getSimpleName());
        }
    }
}
