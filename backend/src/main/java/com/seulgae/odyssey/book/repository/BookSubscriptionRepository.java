package com.seulgae.odyssey.book.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.seulgae.odyssey.book.entity.BookSubscription;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 문제집 구독 조회·저장 (Spring Data JPA).
 *
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.entity.BookSubscription
 */
public interface BookSubscriptionRepository extends JpaRepository<BookSubscription, Long> {

    /**
     * 회원의 책 구독을 찾는다.
     *
     * @param bookId (Long) 책 ID
     * @param memberId (Long) 회원 ID
     * @return 구독 (없으면 empty)
     */
    Optional<BookSubscription> findByBookIdAndMemberId(Long bookId, Long memberId);

    /**
     * 책에 구독이 하나라도 있는지 확인한다. (삭제 여부는 카운터가 아니라 실제 구독으로 판단)
     *
     * @param bookId (Long) 책 ID
     * @return 구독이 있으면 true
     */
    boolean existsByBookId(Long bookId);

    /**
     * 학습 진도에 연결된 구독을 찾는다.
     *
     * @param studyId (Long) 학습 진도 ID
     * @return 구독 (일반 학습이면 empty)
     */
    Optional<BookSubscription> findByStudyId(Long studyId);

    /**
     * 회원의 구독 중 주어진 책들의 것만 찾는다. (목록 화면용)
     *
     * @param memberId (Long) 회원 ID
     * @param bookIds (Collection&lt;Long&gt;) 책 ID 목록
     * @return 구독 목록
     */
    List<BookSubscription> findByMemberIdAndBookIdIn(Long memberId, Collection<Long> bookIds);

    /**
     * 회원의 모든 구독을 찾는다. (학습 진도 화면에서 연결 표시용)
     *
     * @param memberId (Long) 회원 ID
     * @return 구독 목록
     */
    List<BookSubscription> findByMemberId(Long memberId);
}
