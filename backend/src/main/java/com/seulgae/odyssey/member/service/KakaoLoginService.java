package com.seulgae.odyssey.member.service;

import com.seulgae.odyssey.member.dto.KakaoLoginResultDTO;

/**
 * 카카오 로그인 서비스. 처음 로그인하면 카카오 회원으로 자동 가입한다.
 *
 * @author seulgae
 * @version 1.0, 카카오 로그인
 * @see com.seulgae.odyssey.member.service.impl.KakaoLoginServiceImpl
 */
public interface KakaoLoginService {

    /**
     * 카카오 로그인을 쓸 수 있는지 확인한다. (REST API 키와 Redirect URI 설정 여부)
     *
     * @return 사용할 수 있으면 true
     */
    boolean enabled();

    /**
     * 카카오 로그인 화면 주소를 만든다.
     *
     * @param state (String) 로그인 위조 방지용 무작위 값
     * @return 카카오 인가 화면 URL
     */
    String authorizeUrl(String state);

    /**
     * 인가 코드로 카카오 회원을 확인하고, 처음이면 회원으로 만든다.
     *
     * @param code (String) 카카오가 콜백으로 넘겨준 인가 코드
     * @return 로그인할 회원과 신규 가입 여부
     * @exception IllegalStateException 카카오 응답이 올바르지 않을 때
     * @exception org.springframework.web.client.RestClientException 카카오 호출이 실패했을 때
     */
    KakaoLoginResultDTO login(String code);
}
