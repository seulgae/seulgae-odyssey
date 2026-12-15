package com.seulgae.odyssey.dashboard.service.impl;

import java.time.LocalDate;
import java.time.ZoneId;

import com.seulgae.odyssey.dashboard.dto.DashboardViewDTO;
import com.seulgae.odyssey.dashboard.repository.DashboardRepository;
import com.seulgae.odyssey.dashboard.service.DashboardService;
import com.seulgae.odyssey.todo.service.TodoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 대시보드 서비스 구현.
 * 숫자 요약은 MyBatis 집계, 목록 미리보기는 할 일 서비스를 재사용한다.
 *
 * @author seulgae
 * @version 1.2, 할 일만 남김 (학습·개발 과제·지원 현황 제거)
 * @see com.seulgae.odyssey.dashboard.repository.DashboardRepository
 */
@Service
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    // 사용자가 한국에 있으므로 '오늘'은 한국 날짜로 계산한다. (서버 시간대와 무관)
    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
    private static final int PREVIEW_SIZE = 5;

    private final DashboardRepository dashboardRepository;
    private final TodoService todoService;

    public DashboardServiceImpl(DashboardRepository dashboardRepository, TodoService todoService) {
        this.dashboardRepository = dashboardRepository;
        this.todoService = todoService;
    }

    @Override
    public DashboardViewDTO getDashboard(Long memberId) {
        LocalDate today = LocalDate.now(ZONE);
        return new DashboardViewDTO(
                dashboardRepository.summarizeTodos(memberId, today),
                todoService.findAll(memberId).stream().filter(t -> !t.completed()).limit(PREVIEW_SIZE).toList());
    }
}
