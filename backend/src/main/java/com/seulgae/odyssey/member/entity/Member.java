package com.seulgae.odyssey.member.entity;

import com.seulgae.odyssey.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 회원 엔티티.
 * 아이디 회원(login_id + password_hash)과 카카오 회원(kakao_id) 두 종류가 있고, 서로 연결하지 않는다.
 *
 * @author seulgae
 * @version 1.1, 카카오 로그인 회원 추가
 * @see "tb_odsy_member"
 */
@Entity
@Table(name = "tb_odsy_member")
public class Member extends BaseTimeEntity {

    /** 닉네임 최대 길이 (tb_odsy_member.nickname VARCHAR(30)) */
    public static final int NICKNAME_MAX_LENGTH = 30;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "member_id")
    private Long id;

    /** 아이디 회원만 값이 있다. */
    @Column(name = "login_id", length = 30, unique = true)
    private String loginId;

    /** 아이디 회원만 값이 있다. */
    @Column(name = "password_hash", length = 100)
    private String passwordHash;

    /** 카카오 회원만 값이 있다. (카카오 회원번호) */
    @Column(name = "kakao_id", unique = true)
    private Long kakaoId;

    @Column(name = "nickname", nullable = false, length = NICKNAME_MAX_LENGTH)
    private String nickname;

    protected Member() {
        // JPA 기본 생성자
    }

    public Member(String loginId, String passwordHash, String nickname) {
        this.loginId = loginId;
        this.passwordHash = passwordHash;
        this.nickname = nickname;
    }

    /**
     * 처음 카카오 로그인한 사용자를 회원으로 만든다.
     *
     * @param kakaoId (long) 카카오 회원번호
     * @param nickname (String) 닉네임 (이미 길이·공백 정리가 끝난 값)
     * @return 저장 전 카카오 회원
     */
    public static Member ofKakao(long kakaoId, String nickname) {
        Member member = new Member();
        member.kakaoId = kakaoId;
        member.nickname = nickname;
        return member;
    }

    /**
     * 카카오 회원인지 확인한다.
     *
     * @return 카카오 회원이면 true
     */
    public boolean isKakaoMember() {
        return kakaoId != null;
    }

    public Long getId() {
        return id;
    }

    public String getLoginId() {
        return loginId;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Long getKakaoId() {
        return kakaoId;
    }

    public String getNickname() {
        return nickname;
    }
}
