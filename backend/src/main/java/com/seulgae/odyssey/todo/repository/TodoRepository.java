package com.seulgae.odyssey.todo.repository;

import java.util.List;
import java.util.Optional;

import com.seulgae.odyssey.todo.entity.Todo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TodoRepository extends JpaRepository<Todo, Long> {

    Optional<Todo> findByIdAndMemberId(Long id, Long memberId);

    /** 미완료 먼저, 마감일 빠른 순(마감일 없는 항목은 뒤), 최근 등록 순 */
    @Query("""
            select t from Todo t
            where t.memberId = :memberId
            order by t.completed asc, t.dueDate asc nulls last, t.id desc
            """)
    List<Todo> findAllForMember(Long memberId);
}
