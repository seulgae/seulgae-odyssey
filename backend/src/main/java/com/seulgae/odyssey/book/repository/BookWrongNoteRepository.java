package com.seulgae.odyssey.book.repository;

import java.util.List;
import java.util.Optional;

import com.seulgae.odyssey.book.entity.BookWrongNote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/**
 * 문제집 오답 노트 저장소. 모든 조회는 회원 ID 로 범위를 좁힌다.
 *
 * @author seulgae
 * @version 1.0, 문제집 오답 노트
 * @see BookWrongNote
 */
public interface BookWrongNoteRepository extends JpaRepository<BookWrongNote, Long> {

    /**
     * 책에서 내가 쓴 오답 노트.
     *
     * @param memberId (Long) 회원 ID
     * @param bookId (Long) 책 ID
     * @return 노트 목록
     */
    List<BookWrongNote> findByMemberIdAndBookId(Long memberId, Long bookId);

    /**
     * 한 문제의 내 오답 노트.
     *
     * @param memberId (Long) 회원 ID
     * @param questionId (Long) 문제 ID
     * @return 노트 (없으면 empty)
     */
    Optional<BookWrongNote> findByMemberIdAndQuestionId(Long memberId, Long questionId);

    /**
     * 책에 쓴 내 오답 노트를 모두 지운다. (구독 취소)
     *
     * @param memberId (Long) 회원 ID
     * @param bookId (Long) 책 ID
     * @return 지운 행 수
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from BookWrongNote n where n.memberId = :memberId and n.bookId = :bookId")
    int deleteByMemberIdAndBookId(Long memberId, Long bookId);
}
