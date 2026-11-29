package com.seulgae.odyssey.todo.repository;

import java.util.List;
import java.util.Optional;

import com.seulgae.odyssey.todo.entity.Todo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/**
 * 할 일 조회·저장 (Spring Data JPA).
 *
 * @author seulgae
 * @version 1.0, 회원별 선택 항목을 단일 쿼리로 삭제
 * @see com.seulgae.odyssey.todo.entity.Todo
 */
public interface TodoRepository extends JpaRepository<Todo, Long> {

    /**
     * 회원의 할 일 하나를 찾는다. 다른 회원의 것이면 찾지 못한다.
     *
     * @param id (Long) 할 일 ID
     * @param memberId (Long) 로그인 회원 ID
     * @return 할 일 (없으면 empty)
     */
    Optional<Todo> findByIdAndMemberId(Long id, Long memberId);

    /**
     * 회원의 할 일 목록. 미완료 먼저, 마감일 빠른 순(마감일 없는 항목은 뒤), 먼저 등록한 순.
     * 마감일이 같으면 등록한 순서대로 보여, ChatGPT로 한꺼번에 넣은 할 일도 해야 할 순서대로 위에서부터 보인다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @return 정렬된 할 일 목록
     */
    @Query("""
            select t from Todo t
            where t.memberId = :memberId
            order by t.completed asc, t.dueDate asc nulls last, t.id asc
            """)
    List<Todo> findAllForMember(Long memberId);

    /**
     * 요청한 ID 중 해당 회원 소유인 할 일만 삭제한다.
     *
     * @param memberId 로그인 회원 ID
     * @param ids 삭제 대상을 지정한 ID 목록
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Todo t where t.memberId = :memberId and t.id in :ids")
    void deleteSelectedForMember(Long memberId, List<Long> ids);
}
