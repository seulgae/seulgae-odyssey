package com.seulgae.odyssey.ingest.dto;

/**
 * 붙여넣기 JSON 의 todos[] 한 항목. null 인 값은 "언급 없음" 으로 보고 기존 값을 유지한다.
 *
 * @author seulgae
 * @version 1.1, ChatGPT 붙여넣기 (화면별 프롬프트)
 * @see ImportPayloadDTO
 */
public record TodoImportItemDTO(String title, String dueDate, String priority, Boolean completed, String memo, String startDate) {
}
