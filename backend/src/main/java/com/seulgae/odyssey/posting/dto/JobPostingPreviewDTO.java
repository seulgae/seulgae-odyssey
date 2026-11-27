package com.seulgae.odyssey.posting.dto;

import java.util.List;

/**
 * 붙여넣기 미리보기.
 *
 * @param rows (List&lt;JobPostingPreviewRowDTO&gt;) 검사를 통과한 공고 (신규/중복)
 * @param errors (List&lt;String&gt;) 오류 (오류 항목은 등록하지 않음)
 * @param newCount (int) 새로 등록될 공고 수
 * @param duplicateCount (int) 이미 있는 공고 수
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see com.seulgae.odyssey.posting.service.JobPostingService
 */
public record JobPostingPreviewDTO(List<JobPostingPreviewRowDTO> rows, List<String> errors, int newCount,
                                  int duplicateCount) {
}
