package com.seulgae.odyssey.book.dto;

/**
 * GPT 채점 프롬프트.
 *
 * @param prompt (String) GPT에 붙여넣을 프롬프트 (채점할 답안이 없으면 빈 문자열)
 * @param pendingCount (int) 채점을 기다리는 서술형 답안 수
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.service.BookGradingService#prompt(Long, Long, Integer)
 */
public record GradingPromptDTO(String prompt, int pendingCount) {
}
