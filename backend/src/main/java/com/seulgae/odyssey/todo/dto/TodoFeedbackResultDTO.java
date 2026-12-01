package com.seulgae.odyssey.todo.dto;

/**
 * AI 피드백 반영 결과.
 *
 * @param savedCount (int) 피드백을 저장한 할 일 수
 * @author seulgae
 * @version 1.0, 보류·완료 내용·AI 피드백
 * @see com.seulgae.odyssey.todo.service.TodoFeedbackService
 */
public record TodoFeedbackResultDTO(int savedCount) {
}
