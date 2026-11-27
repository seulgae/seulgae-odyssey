package com.seulgae.odyssey.member.client;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;

import com.seulgae.odyssey.member.dto.KakaoUserDTO;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * 카카오 OAuth 2.0 인가 코드 흐름의 외부 호출 (인가 주소 생성, 토큰 교환, 사용자 정보 조회).
 * 카카오 액세스 토큰은 사용자 정보를 읽는 데만 쓰고 저장하지 않는다.
 * 테스트에서는 이 클래스를 대역(mock)으로 바꿔 외부 호출 없이 검증한다.
 *
 * @author seulgae
 * @version 1.0, 카카오 로그인 (슬개 기술 연구소 구현 참고)
 * @see KakaoProperties
 */
@Component
public class KakaoClient {

    private static final String AUTHORIZE_URL = "https://kauth.kakao.com/oauth/authorize";
    private static final String TOKEN_URL = "https://kauth.kakao.com/oauth/token";
    private static final String USER_URL = "https://kapi.kakao.com/v2/user/me";
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final KakaoProperties properties;
    private final RestClient http;

    public KakaoClient(KakaoProperties properties) {
        this.properties = properties;
        // 카카오 응답이 늦어도 로그인 요청이 무한정 붙잡히지 않도록 연결·응답 대기 시간을 제한한다.
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(TIMEOUT).build());
        factory.setReadTimeout(TIMEOUT);
        this.http = RestClient.builder().requestFactory(factory).build();
    }

    /**
     * 카카오 로그인 화면 주소를 만든다. 동의 항목은 닉네임(profile_nickname)만 요청한다.
     *
     * @param state (String) 로그인 위조 방지용 무작위 값 (콜백에서 같은지 대조)
     * @return 카카오 인가 화면 URL
     */
    public String authorizeUrl(String state) {
        return UriComponentsBuilder.fromUriString(AUTHORIZE_URL)
                .queryParam("response_type", "code")
                .queryParam("client_id", properties.clientId())
                .queryParam("redirect_uri", properties.redirectUri())
                .queryParam("scope", "profile_nickname")
                .queryParam("state", state)
                .encode().build().toUriString();
    }

    /**
     * 인가 코드를 액세스 토큰으로 바꾼 뒤 카카오 회원번호와 닉네임을 읽는다.
     *
     * @param code (String) 카카오가 콜백으로 넘겨준 인가 코드
     * @return 카카오 사용자 정보
     * @exception IllegalStateException 토큰이나 회원번호가 응답에 없을 때
     * @exception org.springframework.web.client.RestClientException 카카오 호출이 실패했을 때
     */
    @SuppressWarnings("unchecked")
    public KakaoUserDTO fetchUser(String code) {
        LinkedMultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "authorization_code");
        form.add("client_id", properties.clientId());
        form.add("redirect_uri", properties.redirectUri());
        form.add("code", code);
        if (!properties.clientSecret().isEmpty()) {
            form.add("client_secret", properties.clientSecret());
        }
        Map<String, Object> token = http.post().uri(TOKEN_URL)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form).retrieve().body(Map.class);
        if (token == null || !(token.get("access_token") instanceof String accessToken)) {
            throw new IllegalStateException("카카오 토큰 응답에 access_token 이 없습니다.");
        }

        Map<String, Object> user = http.get().uri(USER_URL)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .retrieve().body(Map.class);
        if (user == null || !(user.get("id") instanceof Number id)) {
            throw new IllegalStateException("카카오 사용자 응답에 id 가 없습니다.");
        }
        return new KakaoUserDTO(id.longValue(), nicknameOf(user));
    }

    // kakao_account.profile.nickname 을 먼저 보고, 없으면 예전 형식 properties.nickname 을 본다.
    private static String nicknameOf(Map<String, Object> user) {
        if (user.get("kakao_account") instanceof Map<?, ?> account
                && account.get("profile") instanceof Map<?, ?> profile
                && profile.get("nickname") instanceof String nickname) {
            return nickname;
        }
        if (user.get("properties") instanceof Map<?, ?> props && props.get("nickname") instanceof String nickname) {
            return nickname;
        }
        return null;
    }
}
