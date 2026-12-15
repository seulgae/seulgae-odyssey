package com.seulgae.odyssey.sync;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.sync.SyncDtos.SyncApplyRequest;
import com.seulgae.odyssey.sync.SyncDtos.SyncApplyResult;
import com.seulgae.odyssey.sync.SyncDtos.SyncSnapshot;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 폰 앱이 내 서버 데이터를 통째로 불러오고(snapshot) 앱 변경을 한 번에 반영하는(apply) API.
 * @author seulgae
 * @version 1.1, apply 반영 추가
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

    /**
     * 앱의 할 일·보상 설정·사용 기록 변경을 한 트랜잭션으로 반영한다. 하나라도 검증에 실패하면 400 이고 아무것도 바뀌지 않는다.
     * @param member 로그인 회원
     * @param request 반영할 변경 묶음
     * @return clientKey → 서버 ID 매핑과 서버에 없던 항목
     */
    @PostMapping("/apply")
    public SyncApplyResult apply(@AuthenticationPrincipal LoginMember member, @RequestBody SyncApplyRequest request) {
        return service.apply(member.memberId(), request);
    }
}
