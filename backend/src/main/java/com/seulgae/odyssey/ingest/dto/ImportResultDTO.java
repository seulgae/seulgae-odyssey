package com.seulgae.odyssey.ingest.dto;

/**
 * 붙여넣기 저장 결과 (신규·수정 건수).
 *
 * @author seulgae
 * @version 1.1, ChatGPT 붙여넣기 (화면별 프롬프트)
 * @see com.seulgae.odyssey.ingest.entity.ImportHistory
 */
public record ImportResultDTO(Long importHistoryId, int createdCount, int updatedCount) {
}
