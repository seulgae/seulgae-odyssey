package com.seulgae.odyssey.global.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 스케줄 작업(아침 요약 생성, Outbox 발행)을 켠다.
 * 각 작업은 자기 설정 스위치(odyssey.*.enabled)가 true 일 때만 빈으로 등록된다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.notification.service.impl.DailySummaryScheduler
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
