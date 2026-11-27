package com.seulgae.odyssey.book.dto;

import java.util.List;

import com.seulgae.odyssey.book.entity.BookCategory;

/**
 * md에서 읽은 책 한 권과 검사 오류.
 * 오류가 하나라도 있으면 등록하지 않는다.
 *
 * @param title (String) 책 제목 ({@code # } 뒤의 글, 없으면 null)
 * @param category (BookCategory) 분야 (book 블록이 없으면 LEARNING)
 * @param description (String) 한 줄 설명 (없으면 null)
 * @param tags (List&lt;String&gt;) 태그
 * @param introMd (String) 첫 챕터 앞의 책 소개 md (없으면 빈 문자열)
 * @param chapters (List&lt;ParsedChapterDTO&gt;) 챕터 목록
 * @param errors (List&lt;String&gt;) 검사 오류 ("2장 1번 문제: ..." 형식)
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.service.impl.BookMarkdownParser
 */
public record ParsedBookDTO(String title, BookCategory category, String description, List<String> tags,
                            String introMd, List<ParsedChapterDTO> chapters, List<String> errors) {

    /**
     * 등록할 수 있는지 확인한다.
     *
     * @return 오류가 없으면 true
     */
    public boolean valid() {
        return errors.isEmpty();
    }

    /**
     * 전체 문제 수를 센다.
     *
     * @return 문제 수
     */
    public int questionCount() {
        return chapters.stream().mapToInt(chapter -> chapter.questions().size()).sum();
    }
}
