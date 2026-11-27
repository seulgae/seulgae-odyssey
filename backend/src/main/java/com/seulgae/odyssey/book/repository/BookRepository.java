package com.seulgae.odyssey.book.repository;

import java.util.Collection;

import com.seulgae.odyssey.book.entity.Book;
import com.seulgae.odyssey.book.entity.BookCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/**
 * 문제집 조회·저장 (Spring Data JPA).
 *
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.entity.Book
 */
public interface BookRepository extends JpaRepository<Book, Long> {

    /**
     * 서재 목록을 검색한다. 숨긴 책은 등록자와 구독자에게만 보인다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param categories (Collection&lt;BookCategory&gt;) 포함할 분야 (전체면 모든 값)
     * @param pattern (String) 소문자 LIKE 패턴 (예: "%jpa%", 검색어 없으면 "%")
     * @param mineOnly (boolean) 내가 등록한 책만
     * @param subscribedOnly (boolean) 내가 구독한 책만
     * @param pageable (Pageable) 페이지·정렬
     * @return 책 페이지
     */
    @Query("""
            select b from Book b
            where (b.hidden = false
                   or b.ownerMemberId = :memberId
                   or exists (select 1 from BookSubscription s where s.bookId = b.id and s.memberId = :memberId))
              and b.category in :categories
              and (lower(b.title) like :pattern escape '\\'
                   or lower(coalesce(b.description, '')) like :pattern escape '\\'
                   or lower(coalesce(b.tags, '')) like :pattern escape '\\')
              and (:mineOnly = false or b.ownerMemberId = :memberId)
              and (:subscribedOnly = false
                   or exists (select 1 from BookSubscription s2 where s2.bookId = b.id and s2.memberId = :memberId))
            """)
    Page<Book> search(Long memberId, Collection<BookCategory> categories, String pattern, boolean mineOnly,
                      boolean subscribedOnly, Pageable pageable);
}
