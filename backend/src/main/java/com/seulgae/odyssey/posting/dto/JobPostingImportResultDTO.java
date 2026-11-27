package com.seulgae.odyssey.posting.dto;

/**
 * 붙여넣기 등록 결과.
 *
 * @param createdCount (int) 새로 등록한 공고 수
 * @param duplicateCount (int) 이미 있어서 건너뛴 수
 * @param errorCount (int) 오류로 건너뛴 수
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see com.seulgae.odyssey.posting.service.JobPostingService
 */
public record JobPostingImportResultDTO(int createdCount, int duplicateCount, int errorCount) {
}
