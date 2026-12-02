package com.seulgae.odyssey.incident.repository;

import java.util.List;
import java.util.Optional;

import com.seulgae.odyssey.incident.entity.DevIncident;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/**
 * 장애 과제 저장소. 모든 조회는 회원 ID 로 범위를 좁힌다.
 *
 * @author seulgae
 * @version 1.1, 바탕이 된 개발 과제로 찾기
 * @see DevIncident
 */
public interface DevIncidentRepository extends JpaRepository<DevIncident, Long> {

    /**
     * 내 장애 과제 한 건.
     *
     * @param id (Long) 장애 과제 ID
     * @param memberId (Long) 회원 ID
     * @return 장애 과제 (남의 것이면 empty)
     */
    Optional<DevIncident> findByIdAndMemberId(Long id, Long memberId);

    /**
     * 개발 과제(할 일)에 붙은 내 장애 과제.
     *
     * @param todoId (Long) 할 일 ID
     * @param memberId (Long) 회원 ID
     * @return 장애 과제 (없으면 empty)
     */
    Optional<DevIncident> findByTodoIdAndMemberId(Long todoId, Long memberId);

    /**
     * 한 개발 과제를 바탕으로 만든 내 장애 과제 (최근 순).
     *
     * @param sourceTodoId (Long) 바탕이 된 개발 과제 ID
     * @param memberId (Long) 회원 ID
     * @return 장애 과제 목록
     */
    List<DevIncident> findBySourceTodoIdAndMemberIdOrderByIdDesc(Long sourceTodoId, Long memberId);

    /**
     * 이미 낸 장애 과제 제목 (최근 순). 출제 때 주제가 겹치지 않게 알려 준다.
     *
     * @param memberId (Long) 회원 ID
     * @return 제목 목록
     */
    @Query("select i.title from DevIncident i where i.memberId = :memberId order by i.id desc")
    List<String> findTitlesByMemberId(Long memberId);
}
