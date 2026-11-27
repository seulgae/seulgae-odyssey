package com.seulgae.odyssey.member.client;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 카카오 로그인 설정 (odyssey.auth.kakao.*).
 * REST API 키와 Redirect URI 가 모두 있을 때만 카카오 로그인이 켜진다. 없으면 화면에서 카카오 버튼을 숨긴다.
 * Client Secret 은 카카오 콘솔에서 "사용함" 으로 둔 경우에만 넣는다.
 *
 * @author seulgae
 * @version 1.0, 카카오 로그인
 * @see KakaoClient
 */
@ConfigurationProperties("odyssey.auth.kakao")
public record KakaoProperties(String clientId, String clientSecret, String redirectUri) {

    public KakaoProperties {
        clientId = blankToEmpty(clientId);
        clientSecret = blankToEmpty(clientSecret);
        redirectUri = blankToEmpty(redirectUri);
    }

    /**
     * 카카오 로그인을 쓸 수 있는 설정인지 확인한다.
     *
     * @return REST API 키와 http(s) Redirect URI 가 모두 있으면 true
     */
    public boolean enabled() {
        return !clientId.isEmpty() && redirectUri.startsWith("http");
    }

    private static String blankToEmpty(String value) {
        return value == null ? "" : value.strip();
    }
}
