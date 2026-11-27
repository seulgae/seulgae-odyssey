package com.seulgae.odyssey.posting.dto;

import java.util.List;

/**
 * GPT 결과 읽기 결과. 오류가 있는 항목은 items 에서 빠지고 errors 에 남는다.
 *
 * @param items (List&lt;JobPostingImportItemDTO&gt;) 검사를 통과한 공고
 * @param errors (List&lt;String&gt;) 오류 ("공고 #2: ..." 형식)
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see com.seulgae.odyssey.posting.service.impl.JobPostingImportParser
 */
public record JobPostingParseResultDTO(List<JobPostingImportItemDTO> items, List<String> errors) {
}
