package com.seulgae.odyssey.research.note.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 글의 필기를 조회한다.
 *
 * @author 길태형
 * @version 1.0, 손글씨 필기 추가
 * @see Note
 */
public interface NoteRepository extends JpaRepository<Note, Long> {

    /**
     * 글의 필기를 쓴 순서대로 조회한다.
     *
     * @param postId 글 식별자
     * @return 필기 목록
     */
    List<Note> findByPostIdOrderByIdAsc(Long postId);

    /**
     * 글에 속한 필기 하나를 찾는다.
     *
     * @param id 필기 식별자
     * @param postId 글 식별자
     * @return 찾은 필기
     */
    Optional<Note> findByIdAndPostId(Long id, Long postId);
}
