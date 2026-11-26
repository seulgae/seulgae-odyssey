package com.seulgae.odyssey.dashboard.controller;

import com.seulgae.odyssey.dashboard.dto.DashboardViewDTO;
import com.seulgae.odyssey.dashboard.service.DashboardService;
import com.seulgae.odyssey.global.security.LoginMember;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 대시보드 API. 로그인 회원의 할 일·학습·지원 현황 요약을 한 번에 돌려준다.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.dashboard.service.DashboardService
 */
@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /**
     * GET /api/v1/dashboard — 대시보드 첫 화면 데이터를 조회한다.
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @return 요약 숫자와 목록 미리보기
     */
    @GetMapping
    public DashboardViewDTO dashboard(@AuthenticationPrincipal LoginMember me) {
        return dashboardService.getDashboard(me.memberId());
    }
}
