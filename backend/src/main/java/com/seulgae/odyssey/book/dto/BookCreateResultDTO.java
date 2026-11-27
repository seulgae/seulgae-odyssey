package com.seulgae.odyssey.book.dto;

/**
 * 문제집 등록 결과.
 *
 * @param bookId (Long) 새 책 ID
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.service.BookService#create(Long, String, boolean)
 */
public record BookCreateResultDTO(Long bookId) {
}
