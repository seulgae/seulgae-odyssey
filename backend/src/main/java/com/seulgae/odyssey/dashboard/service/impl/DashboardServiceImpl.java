package com.seulgae.odyssey.dashboard.service.impl;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumMap;

import com.seulgae.odyssey.dashboard.dto.DashboardViewDTO;
import com.seulgae.odyssey.dashboard.repository.DashboardRepository;
import com.seulgae.odyssey.dashboard.service.DashboardService;
import com.seulgae.odyssey.job.entity.JobApplicationStatus;
import com.seulgae.odyssey.todo.service.TodoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 대시보드 서비스 구현.
 * 할 일과 회사 지원 현황의 집계 및 목록 미리보기를 구성한다.
 *
 * @author seulgae
 * @version 1.3, 회사 지원 현황 요약 추가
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
        var jobCounts = new EnumMap<JobApplicationStatus, Long>(JobApplicationStatus.class);
        dashboardRepository.countJobApplicationsByStatus(memberId)
                .forEach(row -> jobCounts.put(row.status(), row.count()));
        return new DashboardViewDTO(
                dashboardRepository.summarizeTodos(memberId, today),
                todoService.findAll(memberId).stream().filter(t -> !t.completed()).limit(PREVIEW_SIZE).toList(),
                jobCounts,
                dashboardRepository.findRecentJobApplications(memberId, PREVIEW_SIZE));
    }
}
