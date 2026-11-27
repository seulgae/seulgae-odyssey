package com.seulgae.odyssey.book.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.seulgae.odyssey.book.entity.BookAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/**
 * 문제집 답안 조회·저장 (Spring Data JPA).
 *
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.entity.BookAnswer
 */
public interface BookAnswerRepository extends JpaRepository<BookAnswer, Long> {

    /**
     * 회원의 문제 답안을 찾는다.
     *
     * @param questionId (Long) 문제 ID
     * @param memberId (Long) 회원 ID
     * @return 답안 (없으면 empty)
     */
    Optional<BookAnswer> findByQuestionIdAndMemberId(Long questionId, Long memberId);

    /**
     * 회원의 답안 중 주어진 문제들의 것만 찾는다.
     *
     * @param memberId (Long) 회원 ID
     * @param questionIds (Collection&lt;Long&gt;) 문제 ID 목록
     * @return 답안 목록
     */
    List<BookAnswer> findByMemberIdAndQuestionIdIn(Long memberId, Collection<Long> questionIds);

    /**
     * 회원이 책에서 답을 제출한 문제 수를 센다. (학습 진도 = 이 값)
     *
     * @param memberId (Long) 회원 ID
     * @param bookId (Long) 책 ID
     * @return 제출한 문제 수
     */
    @Query("""
            select count(a) from BookAnswer a
            where a.memberId = :memberId
              and a.questionId in (select q.id from BookQuestion q where q.bookId = :bookId)
            """)
    long countSubmitted(Long memberId, Long bookId);

    /**
     * 회원이 책에 남긴 답안을 모두 지운다. (구독 취소)
     *
     * @param memberId (Long) 회원 ID
     * @param bookId (Long) 책 ID
     * @return 지운 행 수
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            delete from BookAnswer a
            where a.memberId = :memberId
              and a.questionId in (select q.id from BookQuestion q where q.bookId = :bookId)
            """)
    int deleteByMemberIdAndBookId(Long memberId, Long bookId);
}
