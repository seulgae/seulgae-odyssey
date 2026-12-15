package com.seulgae.odyssey.sync;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.sync.SyncDtos.SyncSnapshot;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 폰 앱이 내 서버 데이터를 통째로 불러오는 API.
 * @author seulgae
 * @version 1.0, snapshot 조회
 * @see SyncService
 */
@RestController
@RequestMapping("/api/v1/sync")
public class SyncController {
    private final SyncService service;

    public SyncController(SyncService service) {
        this.service = service;
    }

    /**
     * 내 할 일·보상 설정·사용 기록 전체를 조회한다.
     * @param member 로그인 회원
     * @return 서버 시각과 내 데이터
     */
    @GetMapping("/snapshot")
    public SyncSnapshot snapshot(@AuthenticationPrincipal LoginMember member) {
        return service.snapshot(member.memberId());
    }
}
