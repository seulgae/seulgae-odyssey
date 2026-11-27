package com.seulgae.odyssey.posting.dto;

import java.time.LocalDate;

/**
 * 붙여넣기 미리보기 한 줄.
 *
 * @param index (int) 붙여넣은 목록에서의 순번 (1부터)
 * @param action (String) NEW(새로 등록) / DUPLICATE(이미 있음)
 * @param companyName (String) 회사 이름
 * @param positionTitle (String) 포지션
 * @param postingUrl (String) 공고 링크
 * @param deadlineDate (LocalDate) 마감일
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see com.seulgae.odyssey.posting.dto.JobPostingPreviewDTO
 */
public record JobPostingPreviewRowDTO(int index, String action, String companyName, String positionTitle,
                                      String postingUrl, LocalDate deadlineDate) {
}
