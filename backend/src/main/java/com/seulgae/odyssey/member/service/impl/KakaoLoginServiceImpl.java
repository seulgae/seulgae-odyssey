package com.seulgae.odyssey.member.service.impl;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.member.client.KakaoClient;
import com.seulgae.odyssey.member.client.KakaoProperties;
import com.seulgae.odyssey.member.dto.KakaoLoginResultDTO;
import com.seulgae.odyssey.member.dto.KakaoUserDTO;
import com.seulgae.odyssey.member.entity.Member;
import com.seulgae.odyssey.member.repository.MemberRepository;
import com.seulgae.odyssey.member.service.KakaoLoginService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/**
 * 카카오 로그인 서비스 구현.
 * 카카오 회원번호로 회원을 찾고, 없으면 카카오 닉네임으로 새 회원을 만든다.
 *
 * @author seulgae
 * @version 1.0, 카카오 로그인
 * @see com.seulgae.odyssey.member.service.KakaoLoginService
 */
@Service
public class KakaoLoginServiceImpl implements KakaoLoginService {

    /** 카카오 닉네임 동의를 하지 않았거나 닉네임이 비어 있을 때 쓰는 이름 */
    static final String DEFAULT_NICKNAME = "오디세이 회원";

    private final KakaoProperties properties;
    private final KakaoClient kakaoClient;
    private final MemberRepository memberRepository;

    public KakaoLoginServiceImpl(KakaoProperties properties, KakaoClient kakaoClient,
                                 MemberRepository memberRepository) {
        this.properties = properties;
        this.kakaoClient = kakaoClient;
        this.memberRepository = memberRepository;
    }

    @Override
    public boolean enabled() {
        return properties.enabled();
    }

    @Override
    public String authorizeUrl(String state) {
        return kakaoClient.authorizeUrl(state);
    }

    /*
     * 카카오 호출(외부 네트워크)은 DB 트랜잭션 밖에서 하고, 저장은 save() 한 번으로 끝낸다.
     * 같은 사람이 콜백을 동시에 두 번 보내 UNIQUE(kakao_id) 충돌이 나면, 먼저 저장된 회원으로 로그인한다.
     */
    @Override
    public KakaoLoginResultDTO login(String code) {
        KakaoUserDTO kakaoUser = kakaoClient.fetchUser(code);
        return memberRepository.findByKakaoId(kakaoUser.id())
                .map(member -> new KakaoLoginResultDTO(LoginMember.from(member), false))
                .orElseGet(() -> signup(kakaoUser));
    }

    private KakaoLoginResultDTO signup(KakaoUserDTO kakaoUser) {
        try {
            Member member = memberRepository.save(Member.ofKakao(kakaoUser.id(), normalizeNickname(kakaoUser.nickname())));
            return new KakaoLoginResultDTO(LoginMember.from(member), true);
        } catch (DataIntegrityViolationException e) {
            Member existing = memberRepository.findByKakaoId(kakaoUser.id()).orElseThrow(() -> e);
            return new KakaoLoginResultDTO(LoginMember.from(existing), false);
        }
    }

    /**
     * 카카오 닉네임을 오디세이 닉네임 규칙(1~30자)에 맞춘다. 연속 공백은 하나로, 길면 글자 단위로 자른다.
     *
     * @param nickname (String) 카카오 닉네임 (없으면 null)
     * @return 저장할 닉네임
     */
    static String normalizeNickname(String nickname) {
        if (nickname == null || nickname.isBlank()) {
            return DEFAULT_NICKNAME;
        }
        String cleaned = nickname.strip().replaceAll("\\s+", " ");
        if (cleaned.codePointCount(0, cleaned.length()) <= Member.NICKNAME_MAX_LENGTH) {
            return cleaned;
        }
        return cleaned.substring(0, cleaned.offsetByCodePoints(0, Member.NICKNAME_MAX_LENGTH));
    }
}
