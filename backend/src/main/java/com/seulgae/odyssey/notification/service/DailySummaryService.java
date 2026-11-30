package com.seulgae.odyssey.notification.service;

import java.time.LocalDateTime;

/**
 * 매일 아침 요약 알림.
 * 회원마다 정한 시각이 지났고, 22시 전이며, 오늘 요약이 아직 없을 때 한 번 만든다.
 * 서버가 꺼져 있다가 켜지면 당일 22시 전까지만 보충하고, 지난 날짜 요약은 만들지 않는다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.notification.service.impl.DailySummaryServiceImpl
 */
public interface DailySummaryService {

    /**
     * 지금 시각 기준으로 요약을 만들어야 하는 회원에게 만든다.
     *
     * @param now (LocalDateTime) 한국 시간 기준 지금
     * @return 새로 만든 요약 수
     */
    int runFor(LocalDateTime now);
}
