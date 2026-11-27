package com.seulgae.odyssey.book.dto;

import java.util.List;

import com.seulgae.odyssey.book.entity.Book;
import com.seulgae.odyssey.book.entity.BookCategory;

/**
 * 서재 목록의 책 표지 한 장.
 *
 * @param id (Long) 책 ID
 * @param title (String) 제목
 * @param category (BookCategory) 분야
 * @param tags (List&lt;String&gt;) 태그
 * @param description (String) 한 줄 설명
 * @param chapterCount (int) 챕터 수
 * @param questionCount (int) 문제 수
 * @param subscriberCount (int) 구독자 수
 * @param mine (boolean) 내가 등록한 책인지
 * @param subscribed (boolean) 내가 구독 중인지
 * @param progressPercent (Integer) 구독 중이면 내 진행률 (아니면 null)
 * @param hidden (boolean) 숨김 여부
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.dto.BookPageDTO
 */
public record BookCardDTO(Long id, String title, BookCategory category, List<String> tags, String description,
                          int chapterCount, int questionCount, int subscriberCount, boolean mine,
                          boolean subscribed, Integer progressPercent, boolean hidden) {

    /**
     * 엔티티와 내 구독 정보로 표지를 만든다.
     *
     * @param book (Book) 책
     * @param memberId (Long) 로그인 회원 ID
     * @param progressPercent (Integer) 구독 중이면 진행률, 아니면 null
     * @return 표지
     */
    public static BookCardDTO of(Book book, Long memberId, Integer progressPercent) {
        return new BookCardDTO(book.getId(), book.getTitle(), book.getCategory(), book.tagList(),
                book.getDescription(), book.getChapterCount(), book.getQuestionCount(), book.getSubscriberCount(),
                book.isOwnedBy(memberId), progressPercent != null, progressPercent, book.isHidden());
    }
}
