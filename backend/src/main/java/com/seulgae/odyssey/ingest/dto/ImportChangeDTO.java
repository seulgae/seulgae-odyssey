package com.seulgae.odyssey.ingest.dto;

/**
 * 기존 항목 수정 시 바뀌는 값 하나 (before → after).
 *
 * @author seulgae
 * @version 1.1, ChatGPT 붙여넣기 (화면별 프롬프트)
 * @see ImportRowDTO
 */
public record ImportChangeDTO(String field, String before, String after) {
}
