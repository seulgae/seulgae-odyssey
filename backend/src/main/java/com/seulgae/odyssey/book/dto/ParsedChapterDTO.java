package com.seulgae.odyssey.book.dto;

import java.util.List;

/**
 * md에서 읽은 챕터 하나.
 *
 * @param seq (int) 챕터 순번 (1부터)
 * @param title (String) 챕터 제목 ({@code ## } 뒤의 글)
 * @param bodyMd (String) 문제 블록을 뺀 본문 md
 * @param questions (List&lt;ParsedQuestionDTO&gt;) 챕터의 문제 (등장 순서)
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.service.impl.BookMarkdownParser
 */
public record ParsedChapterDTO(int seq, String title, String bodyMd, List<ParsedQuestionDTO> questions) {
}
