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
 * 아이디(login_id)와 비밀번호(password_hash)로 로그인한다.
 *
 * @author seulgae
 * @version 1.2, 카카오 로그인 제거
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

    @Column(name = "login_id", nullable = false, length = 30, unique = true)
    private String loginId;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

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

    public Long getId() {
        return id;
    }

    public String getLoginId() {
        return loginId;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getNickname() {
        return nickname;
    }
}
