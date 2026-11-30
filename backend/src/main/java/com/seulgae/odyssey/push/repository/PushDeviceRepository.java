package com.seulgae.odyssey.push.repository;

import java.util.List;
import java.util.Optional;

import com.seulgae.odyssey.push.entity.PushDevice;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 푸시 기기 조회·저장 (Spring Data JPA).
 *
 * @author seulgae
 * @version 1.0, 모바일 푸시 알림
 * @see com.seulgae.odyssey.push.entity.PushDevice
 */
public interface PushDeviceRepository extends JpaRepository<PushDevice, Long> {

    /**
     * 토큰으로 기기를 찾는다. (회원 상관없이)
     *
     * @param token (String) FCM 등록 토큰
     * @return 기기 (없으면 empty)
     */
    Optional<PushDevice> findByToken(String token);

    /**
     * 내 기기 중 토큰이 같은 것. 다른 회원의 것이면 찾지 못한다.
     *
     * @param token (String) FCM 등록 토큰
     * @param memberId (Long) 회원 ID
     * @return 기기 (없으면 empty)
     */
    Optional<PushDevice> findByTokenAndMemberId(String token, Long memberId);

    /**
     * 회원의 푸시 받는 기기 (등록 순).
     *
     * @param memberId (Long) 회원 ID
     * @return 기기 목록
     */
    List<PushDevice> findByMemberIdAndEnabledTrueOrderById(Long memberId);
}
