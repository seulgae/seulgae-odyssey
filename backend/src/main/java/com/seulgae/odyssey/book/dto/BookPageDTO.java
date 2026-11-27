package com.seulgae.odyssey.book.dto;

import java.util.List;

/**
 * 서재 목록 한 페이지.
 *
 * @param items (List&lt;BookCardDTO&gt;) 책 표지 (최대 12권)
 * @param page (int) 현재 페이지 (0부터)
 * @param totalPages (int) 전체 페이지 수
 * @param totalElements (long) 조건에 맞는 전체 책 수
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.service.BookService
 */
public record BookPageDTO(List<BookCardDTO> items, int page, int totalPages, long totalElements) {
}
