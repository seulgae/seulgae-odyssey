package com.seulgae.odyssey.book.dto;

import java.util.List;

import com.seulgae.odyssey.book.entity.BookCategory;

/**
 * 문제집 md 미리보기 결과. errors 가 비어 있어야 등록할 수 있다.
 *
 * @param title (String) 책 제목
 * @param category (BookCategory) 분야
 * @param chapterCount (int) 챕터 수
 * @param questionCount (int) 문제 수
 * @param chapterTitles (List&lt;String&gt;) 챕터 제목 목록
 * @param errors (List&lt;String&gt;) 검사 오류
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.service.BookService#preview(String)
 */
public record BookPreviewDTO(String title, BookCategory category, int chapterCount, int questionCount,
                             List<String> chapterTitles, List<String> errors) {

    /**
     * 파서 결과를 미리보기 응답으로 바꾼다.
     *
     * @param parsed (ParsedBookDTO) 파서 결과
     * @return 미리보기 응답
     */
    public static BookPreviewDTO from(ParsedBookDTO parsed) {
        return new BookPreviewDTO(parsed.title(), parsed.category(), parsed.chapters().size(),
                parsed.questionCount(), parsed.chapters().stream().map(ParsedChapterDTO::title).toList(),
                parsed.errors());
    }
}
