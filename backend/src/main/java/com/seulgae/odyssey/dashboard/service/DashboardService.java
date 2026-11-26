package com.seulgae.odyssey.dashboard.service;

import com.seulgae.odyssey.dashboard.dto.DashboardViewDTO;

public interface DashboardService {

    DashboardViewDTO getDashboard(Long memberId);
}
