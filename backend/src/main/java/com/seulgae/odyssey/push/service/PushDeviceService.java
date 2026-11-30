package com.seulgae.odyssey.push.service;

import com.seulgae.odyssey.push.dto.PushConfigDTO;
import com.seulgae.odyssey.push.dto.PushDeviceRequestDTO;

/**
 * 내 기기(FCM 등록 토큰) 등록·해제.
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.service.impl.PushDeviceServiceImpl
 */
public interface PushDeviceService {

    /**
     * 이 기기를 등록한다. 같은 토큰이 다른 회원 것이었다면 나에게 옮긴다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param request (PushDeviceRequestDTO) 토큰·플랫폼
     */
    void register(Long memberId, PushDeviceRequestDTO request);

    /**
     * 이 기기를 해제한다. (로그아웃·푸시 끄기)
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param token (String) FCM 등록 토큰
     * @exception com.seulgae.odyssey.global.error.NotFoundException 내 기기가 아닐 때
     */
    void unregister(Long memberId, String token);

    /**
     * 서버의 푸시 사용 가능 여부.
     *
     * @return FCM·Kafka 설정 상태
     */
    PushConfigDTO config();
}
