package com.seulgae.odyssey.dashboard.dto;

/**
 * 개발 과제 집계 (MyBatis 결과를 컬럼 이름 → 생성자 인자 이름으로 매핑).
 *
 * @param openCount (Long) 끝나지 않은 개발 과제 수
 * @param inProgressCount (Long) 오늘이 기간(시작일~마감일) 안에 있는 과제 수
 * @param overdueCount (Long) 마감일이 지났는데 끝나지 않은 과제 수
 * @param completedCount (Long) 끝낸 과제 수
 * @author seulgae
 * @version 1.0, 대시보드 개발 과제 분리
 * @see com.seulgae.odyssey.dashboard.repository.DashboardRepository
 */
public record DevAssignmentSummaryDTO(Long openCount, Long inProgressCount, Long overdueCount, Long completedCount) {
}
