package com.seulgae.odyssey.book.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * GPT 채점 결과 붙여넣기 요청.
 *
 * @param rawText (String) GPT 답변 원문 (```json 블록 또는 JSON)
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.service.BookGradingService#apply(Long, Long, String)
 */
public record GradesRequestDTO(
        @NotBlank(message = "GPT 채점 결과를 붙여넣어 주세요.")
        @Size(max = 100_000, message = "붙여넣은 내용이 너무 깁니다.")
        String rawText) {
}
