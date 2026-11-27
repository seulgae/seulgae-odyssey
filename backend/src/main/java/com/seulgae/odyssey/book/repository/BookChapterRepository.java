package com.seulgae.odyssey.book.repository;

import java.util.List;
import java.util.Optional;

import com.seulgae.odyssey.book.entity.BookChapter;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 문제집 챕터 조회·저장 (Spring Data JPA).
 *
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.entity.BookChapter
 */
public interface BookChapterRepository extends JpaRepository<BookChapter, Long> {

    /**
     * 책의 챕터를 순서대로 찾는다.
     *
     * @param bookId (Long) 책 ID
     * @return 챕터 목록 (seq 오름차순)
     */
    List<BookChapter> findByBookIdOrderBySeq(Long bookId);

    /**
     * 책의 특정 챕터를 찾는다.
     *
     * @param bookId (Long) 책 ID
     * @param seq (int) 챕터 순번 (1부터)
     * @return 챕터 (없으면 empty)
     */
    Optional<BookChapter> findByBookIdAndSeq(Long bookId, int seq);
}
