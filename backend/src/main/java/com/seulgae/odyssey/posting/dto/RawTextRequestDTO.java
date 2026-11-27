package com.seulgae.odyssey.posting.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * GPT 답변 붙여넣기 요청.
 *
 * @param rawText (String) GPT 답변 원문
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see com.seulgae.odyssey.posting.controller.JobPostingController
 */
public record RawTextRequestDTO(
        @NotBlank(message = "GPT 답변을 붙여넣어 주세요.")
        @Size(max = 100_000, message = "붙여넣은 내용이 너무 깁니다.")
        String rawText) {
}
