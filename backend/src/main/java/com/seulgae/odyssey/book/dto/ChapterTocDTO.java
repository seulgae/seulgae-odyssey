package com.seulgae.odyssey.book.dto;

/**
 * 목차의 챕터 한 줄.
 *
 * @param seq (int) 챕터 순번 (1부터)
 * @param title (String) 챕터 제목
 * @param questionCount (int) 챕터의 문제 수
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.dto.BookDetailDTO
 */
public record ChapterTocDTO(int seq, String title, int questionCount) {
}
