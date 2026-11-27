package com.seulgae.odyssey.book.dto;

import java.util.List;

/**
 * 챕터 한 장: 본문 md와 문제, 내 답안.
 *
 * @param seq (int) 챕터 순번
 * @param title (String) 챕터 제목
 * @param bodyMd (String) 본문 md
 * @param questions (List&lt;QuestionViewDTO&gt;) 문제 (등장 순서)
 * @param hasPrev (boolean) 이전 챕터가 있는지
 * @param hasNext (boolean) 다음 챕터가 있는지
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.service.BookService#chapter(Long, Long, int)
 */
public record ChapterViewDTO(int seq, String title, String bodyMd, List<QuestionViewDTO> questions,
                             boolean hasPrev, boolean hasNext) {
}
