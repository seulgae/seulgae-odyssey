package com.seulgae.odyssey.dashboard.controller;

import com.seulgae.odyssey.dashboard.dto.DashboardViewDTO;
import com.seulgae.odyssey.dashboard.service.DashboardService;
import com.seulgae.odyssey.global.security.LoginMember;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public DashboardViewDTO dashboard(@AuthenticationPrincipal LoginMember me) {
        return dashboardService.getDashboard(me.memberId());
    }
}
