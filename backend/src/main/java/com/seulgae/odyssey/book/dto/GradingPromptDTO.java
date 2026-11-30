package com.seulgae.odyssey.book.dto;

/**
 * AI 채점 프롬프트. 서술형 채점과 메모 설명 요청을 한 번에 담는다.
 *
 * @param prompt (String) AI에 붙여넣을 프롬프트 (채점할 답안도 설명할 메모도 없으면 빈 문자열)
 * @param pendingCount (int) 채점을 기다리는 서술형 답안 수
 * @param pendingMemoCount (int) 설명을 기다리는 메모 수
 * @author seulgae
 * @version 1.1, 문제집 메모
 * @see com.seulgae.odyssey.book.service.BookGradingService#prompt(Long, Long, Integer)
 */
public record GradingPromptDTO(String prompt, int pendingCount, int pendingMemoCount) {
}
