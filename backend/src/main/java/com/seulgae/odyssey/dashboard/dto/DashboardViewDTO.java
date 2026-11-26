package com.seulgae.odyssey.dashboard.dto;

import java.util.List;
import java.util.Map;

import com.seulgae.odyssey.job.dto.JobApplicationViewDTO;
import com.seulgae.odyssey.study.dto.StudyViewDTO;
import com.seulgae.odyssey.todo.dto.TodoViewDTO;

/**
 * 대시보드 첫 화면 한 번에 필요한 데이터.
 * - 숫자 요약: MyBatis 집계 쿼리
 * - 목록 미리보기: 각 도메인 서비스 재사용
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.dashboard.service.DashboardService
 */
public record DashboardViewDTO(
        TodoSummaryDTO todo,
        List<TodoViewDTO> upcomingTodos,
        StudySummaryDTO study,
        List<StudyViewDTO> activeStudies,
        Map<String, Long> jobStatusCounts,
        List<JobApplicationViewDTO> recentJobApplications) {
}
