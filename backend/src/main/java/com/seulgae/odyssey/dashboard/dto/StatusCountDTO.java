package com.seulgae.odyssey.dashboard.dto;

/**
 * 지원 현황 단계별 건수 한 줄 (MyBatis 집계 결과).
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.dashboard.repository.DashboardRepository
 */
public record StatusCountDTO(String status, Long count) {
}
