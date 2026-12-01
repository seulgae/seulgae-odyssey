package com.seulgae.odyssey.todo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * AI 피드백 결과 붙여넣기 요청.
 *
 * @param rawText (String) AI 답변 원문 (```json 블록 또는 JSON)
 * @author seulgae
 * @version 1.0, 보류·완료 내용·AI 피드백
 * @see com.seulgae.odyssey.todo.service.TodoFeedbackService
 */
public record TodoFeedbackRequestDTO(
        @NotBlank(message = "AI 피드백 결과를 붙여넣어 주세요.")
        @Size(max = 100_000, message = "붙여넣은 내용이 너무 깁니다.") String rawText) {
}
