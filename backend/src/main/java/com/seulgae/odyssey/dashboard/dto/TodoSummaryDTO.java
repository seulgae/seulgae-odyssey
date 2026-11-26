package com.seulgae.odyssey.dashboard.dto;

/**
 * 할 일 집계 (MyBatis 결과를 컬럼 이름 → 생성자 인자 이름으로 매핑).
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.dashboard.repository.DashboardRepository
 */
public record TodoSummaryDTO(Long openCount, Long dueTodayCount, Long overdueCount, Long completedCount) {
}
