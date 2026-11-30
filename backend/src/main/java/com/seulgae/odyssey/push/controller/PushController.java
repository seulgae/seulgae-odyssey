package com.seulgae.odyssey.push.controller;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.push.dto.PushConfigDTO;
import com.seulgae.odyssey.push.dto.PushDeviceRequestDTO;
import com.seulgae.odyssey.push.service.PushDeviceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 모바일 푸시 기기 등록·해제와 서버 준비 상태 API. 모두 로그인이 필요하다.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.service.PushDeviceService
 */
@RestController
public class PushController {

    private final PushDeviceService deviceService;

    public PushController(PushDeviceService deviceService) {
        this.deviceService = deviceService;
    }

    /**
     * 이 기기 등록 (토큰 갱신 포함).
     *
     * @param me (LoginMember) 로그인 회원
     * @param request (PushDeviceRequestDTO) 토큰·플랫폼
     */
    @PostMapping("/api/v1/push-devices")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void register(@AuthenticationPrincipal LoginMember me, @Valid @RequestBody PushDeviceRequestDTO request) {
        deviceService.register(me.memberId(), request);
    }

    /**
     * 이 기기 해제 (본인 기기만).
     *
     * @param me (LoginMember) 로그인 회원
     * @param token (String) FCM 등록 토큰
     */
    @DeleteMapping("/api/v1/push-devices")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unregister(@AuthenticationPrincipal LoginMember me, @RequestParam String token) {
        deviceService.unregister(me.memberId(), token);
    }

    /**
     * 서버의 푸시 준비 상태.
     *
     * @return FCM·Kafka 설정 상태
     */
    @GetMapping("/api/v1/push/config")
    public PushConfigDTO config() {
        return deviceService.config();
    }
}
