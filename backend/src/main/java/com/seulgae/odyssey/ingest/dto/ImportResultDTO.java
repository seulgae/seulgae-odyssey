package com.seulgae.odyssey.ingest.dto;

/** 저장 결과 */
public record ImportResultDTO(Long importHistoryId, int createdCount, int updatedCount) {
}
