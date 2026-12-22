package com.seulgae.odyssey.dashboard.dto;

import java.util.List;
import java.util.Map;

import com.seulgae.odyssey.job.entity.JobApplicationStatus;
import com.seulgae.odyssey.todo.dto.TodoViewDTO;

/**
 * 대시보드 첫 화면 한 번에 필요한 데이터.
 * - 숫자 요약: MyBatis 집계 쿼리
 * - 목록 미리보기: 다가오는 할 일과 최근 지원 내역
 *
 * @author seulgae
 * @version 1.3, 회사 지원 현황 요약 추가
 * @see com.seulgae.odyssey.dashboard.service.DashboardService
 */
public record DashboardViewDTO(
        TodoSummaryDTO todo,
        List<TodoViewDTO> upcomingTodos,
        Map<JobApplicationStatus, Long> jobStatusCounts,
        List<RecentJobApplicationDTO> recentJobApplications) {
}
