package com.seulgae.odyssey.book.dto;

/**
 * AI 채점 결과 반영 결과.
 *
 * @param gradedCount (int) 점수를 저장한 답안 수
 * @param explainedCount (int) 설명을 저장한 메모 수
 * @author seulgae
 * @version 1.1, 문제집 메모
 * @see com.seulgae.odyssey.book.service.BookGradingService#apply(Long, Long, String)
 */
public record GradeResultDTO(int gradedCount, int explainedCount) {
}
