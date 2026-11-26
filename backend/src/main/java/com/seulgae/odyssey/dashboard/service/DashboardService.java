package com.seulgae.odyssey.dashboard.service;

import com.seulgae.odyssey.dashboard.dto.DashboardViewDTO;

/**
 * 대시보드 서비스.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.dashboard.service.impl.DashboardServiceImpl
 */
public interface DashboardService {

    /**
     * 대시보드 첫 화면 데이터를 만든다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @return 요약 숫자와 목록 미리보기 (각 5건)
     */
    DashboardViewDTO getDashboard(Long memberId);
}
