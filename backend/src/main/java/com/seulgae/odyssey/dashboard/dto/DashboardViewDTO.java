package com.seulgae.odyssey.dashboard.dto;

import java.util.List;

import com.seulgae.odyssey.todo.dto.TodoViewDTO;

/**
 * 대시보드 첫 화면 한 번에 필요한 데이터.
 * - 숫자 요약: MyBatis 집계 쿼리
 * - 목록 미리보기: 할 일 서비스 재사용
 *
 * @author seulgae
 * @version 1.2, 할 일만 남김 (학습·개발 과제·지원 현황 제거)
 * @see com.seulgae.odyssey.dashboard.service.DashboardService
 */
public record DashboardViewDTO(
        TodoSummaryDTO todo,
        List<TodoViewDTO> upcomingTodos) {
}
