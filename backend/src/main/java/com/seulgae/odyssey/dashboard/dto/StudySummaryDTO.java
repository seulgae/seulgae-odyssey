package com.seulgae.odyssey.dashboard.dto;

/**
 * 학습 집계. averageProgress 는 전체 항목 진행률 평균(0~100)이다.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.dashboard.repository.DashboardRepository
 */
public record StudySummaryDTO(Long totalCount, Long inProgressCount, Long completedCount, Integer averageProgress) {
}
