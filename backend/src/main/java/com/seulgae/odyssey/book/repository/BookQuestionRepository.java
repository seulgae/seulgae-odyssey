package com.seulgae.odyssey.book.repository;

import java.util.List;

import com.seulgae.odyssey.book.entity.BookQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 문제집 문제 조회·저장 (Spring Data JPA).
 *
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.entity.BookQuestion
 */
public interface BookQuestionRepository extends JpaRepository<BookQuestion, Long> {

    /**
     * 챕터의 문제를 순서대로 찾는다.
     *
     * @param chapterId (Long) 챕터 ID
     * @return 문제 목록 (seq 오름차순)
     */
    List<BookQuestion> findByChapterIdOrderBySeq(Long chapterId);

    /**
     * 책의 모든 문제를 순서대로 찾는다.
     *
     * @param bookId (Long) 책 ID
     * @return 문제 목록 (seq 오름차순)
     */
    List<BookQuestion> findByBookIdOrderBySeq(Long bookId);
}
