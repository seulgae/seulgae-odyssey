package com.seulgae.odyssey.book.dto;

import java.util.List;

import com.seulgae.odyssey.book.entity.BookCategory;

/**
 * 책 보기 화면의 책 정보와 목차.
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
 * @param progressPercent (Integer) 구독 중이면 내 진행률
 * @param hidden (boolean) 숨김 여부
 * @param introMd (String) 책 소개 md
 * @param pendingGradeCount (int) 내 채점 대기 서술형 답안 수
 * @param pendingMemoCount (int) AI 설명을 기다리는 내 메모 수
 * @param chapters (List&lt;ChapterTocDTO&gt;) 목차
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.service.BookService#get(Long, Long)
 */
public record BookDetailDTO(Long id, String title, BookCategory category, List<String> tags, String description,
                            int chapterCount, int questionCount, int subscriberCount, boolean mine,
                            boolean subscribed, Integer progressPercent, boolean hidden, String introMd,
                            int pendingGradeCount, int pendingMemoCount, List<ChapterTocDTO> chapters) {

    /**
     * 표지 정보에 소개·목차를 붙인다.
     *
     * @param card (BookCardDTO) 표지 정보
     * @param introMd (String) 책 소개 md
     * @param pendingGradeCount (int) 채점 대기 수
     * @param pendingMemoCount (int) 설명 대기 메모 수
     * @param chapters (List&lt;ChapterTocDTO&gt;) 목차
     * @return 책 정보
     */
    public static BookDetailDTO of(BookCardDTO card, String introMd, int pendingGradeCount,
                                   int pendingMemoCount, List<ChapterTocDTO> chapters) {
        return new BookDetailDTO(card.id(), card.title(), card.category(), card.tags(), card.description(),
                card.chapterCount(), card.questionCount(), card.subscriberCount(), card.mine(), card.subscribed(),
                card.progressPercent(), card.hidden(), introMd, pendingGradeCount, pendingMemoCount,
                chapters);
    }
}
