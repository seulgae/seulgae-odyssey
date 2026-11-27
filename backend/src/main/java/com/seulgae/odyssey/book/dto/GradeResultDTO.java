package com.seulgae.odyssey.book.dto;

/**
 * GPT 채점 결과 반영 결과.
 *
 * @param gradedCount (int) 점수를 저장한 답안 수
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.service.BookGradingService#apply(Long, Long, String)
 */
public record GradeResultDTO(int gradedCount) {
}
