package com.seulgae.odyssey.book.dto;

/**
 * 구독 취소 결과.
 *
 * @param bookDeleted (boolean) 숨긴 책의 마지막 구독자라 책까지 지워졌는지
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.service.BookSubscriptionService#unsubscribe(Long, Long)
 */
public record UnsubscribeResultDTO(boolean bookDeleted) {
}
