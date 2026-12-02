package com.seulgae.odyssey.dashboard.service.impl;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.seulgae.odyssey.dashboard.dto.DashboardViewDTO;
import com.seulgae.odyssey.dashboard.dto.StatusCountDTO;
import com.seulgae.odyssey.dashboard.repository.DashboardRepository;
import com.seulgae.odyssey.dashboard.service.DashboardService;
import com.seulgae.odyssey.job.entity.JobApplicationStatus;
import com.seulgae.odyssey.job.service.JobApplicationService;
import com.seulgae.odyssey.study.entity.StudyStatus;
import com.seulgae.odyssey.study.service.StudyService;
import com.seulgae.odyssey.todo.service.TodoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 대시보드 서비스 구현.
 * 숫자 요약은 MyBatis 집계, 목록 미리보기는 각 도메인 서비스를 재사용한다.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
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
    private final StudyService studyService;
    private final JobApplicationService jobApplicationService;

    public DashboardServiceImpl(DashboardRepository dashboardRepository, TodoService todoService,
                                StudyService studyService, JobApplicationService jobApplicationService) {
        this.dashboardRepository = dashboardRepository;
        this.todoService = todoService;
        this.studyService = studyService;
        this.jobApplicationService = jobApplicationService;
    }

    @Override
    public DashboardViewDTO getDashboard(Long memberId) {
        LocalDate today = LocalDate.now(ZONE);
        return new DashboardViewDTO(
                dashboardRepository.summarizeTodos(memberId, today),
                dashboardRepository.summarizeDevAssignments(memberId, today),
                todoService.findAll(memberId).stream()
                        .filter(t -> !t.completed() && !t.developmentAssignment()).limit(PREVIEW_SIZE).toList(),
                dashboardRepository.summarizeStudies(memberId),
                studyService.findAll(memberId).stream()
                        .filter(s -> s.status() != StudyStatus.COMPLETED).limit(PREVIEW_SIZE).toList(),
                jobStatusCounts(memberId),
                jobApplicationService.findAll(memberId).stream().limit(PREVIEW_SIZE).toList());
    }

    // 건수가 0인 단계도 화면에 보여야 하므로 모든 단계를 0으로 먼저 채운다.
    private Map<String, Long> jobStatusCounts(Long memberId) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (JobApplicationStatus status : JobApplicationStatus.values()) {
            counts.put(status.name(), 0L);
        }
        List<StatusCountDTO> rows = dashboardRepository.countJobApplicationsByStatus(memberId);
        rows.forEach(row -> counts.put(row.status(), row.count()));
        return counts;
    }
}
