package com.seulgae.odyssey.book.repository;

import java.util.List;
import java.util.Optional;

import com.seulgae.odyssey.book.entity.BookMemo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/**
 * 문제집 메모 조회·저장 (Spring Data JPA).
 *
 * @author seulgae
 * @version 1.0, 문제집 메모
 * @see com.seulgae.odyssey.book.entity.BookMemo
 */
public interface BookMemoRepository extends JpaRepository<BookMemo, Long> {

    /**
     * 내 메모 (남긴 순서대로).
     *
     * @param memberId (Long) 회원 ID
     * @param bookId (Long) 책 ID
     * @return 메모 목록
     */
    List<BookMemo> findByMemberIdAndBookIdOrderById(Long memberId, Long bookId);

    /**
     * 내 메모 하나. 다른 회원의 것이면 찾지 못한다.
     *
     * @param id (Long) 메모 ID
     * @param memberId (Long) 회원 ID
     * @return 메모 (없으면 empty)
     */
    Optional<BookMemo> findByIdAndMemberId(Long id, Long memberId);

    /**
     * 아직 설명받지 않은 내 메모 수.
     *
     * @param memberId (Long) 회원 ID
     * @param bookId (Long) 책 ID
     * @return 대기 메모 수
     */
    long countByMemberIdAndBookIdAndExplanationIsNull(Long memberId, Long bookId);

    /**
     * 책에 남긴 내 메모를 모두 지운다. (구독 취소)
     *
     * @param memberId (Long) 회원 ID
     * @param bookId (Long) 책 ID
     * @return 지운 수
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from BookMemo m where m.memberId = :memberId and m.bookId = :bookId")
    int deleteByMemberIdAndBookId(Long memberId, Long bookId);
}
