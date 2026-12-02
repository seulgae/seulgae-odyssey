package com.seulgae.odyssey.dashboard.dto;

/**
 * 일반 할 일 집계 (개발 과제 제외, MyBatis 결과를 컬럼 이름 → 생성자 인자 이름으로 매핑).
 *
 * @param openCount (Long) 끝나지 않은 할 일 수 (보류 포함)
 * @param dueTodayCount (Long) 오늘 마감인 미완료 할 일 수
 * @param overdueCount (Long) 기한이 지난 미완료 할 일 수
 * @param heldCount (Long) 보류 중인 할 일 수
 * @param completedCount (Long) 완료한 할 일 수
 * @author seulgae
 * @version 1.1, 개발 과제 제외·보류 건수
 * @see com.seulgae.odyssey.dashboard.repository.DashboardRepository
 */
public record TodoSummaryDTO(Long openCount, Long dueTodayCount, Long overdueCount, Long heldCount,
                             Long completedCount) {
}
