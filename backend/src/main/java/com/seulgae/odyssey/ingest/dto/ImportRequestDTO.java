package com.seulgae.odyssey.ingest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 사용자가 붙여넣은 ChatGPT 답변 원문 (코드 블록·앞뒤 설명이 섞여 있어도 된다).
 *
 * @author seulgae
 * @version 1.1, ChatGPT 붙여넣기 (화면별 프롬프트)
 * @see com.seulgae.odyssey.ingest.controller.ImportController
 */
public record ImportRequestDTO(
        @NotBlank(message = "ChatGPT 답변을 붙여넣어 주세요.")
        @Size(max = 50_000, message = "붙여넣은 내용이 너무 깁니다. (50,000자 이하)")
        String rawText) {
}
