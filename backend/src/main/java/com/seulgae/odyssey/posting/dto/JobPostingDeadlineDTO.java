package com.seulgae.odyssey.posting.dto;

import java.time.LocalDate;

/**
 * 달력에 표시할 채용 공고의 마감 요약.
 *
 * @author seulgae
 * @version 1.0, 채용 공고 달력 조회 추가
 * @see com.seulgae.odyssey.posting.repository.JobPostingRepository
 * @param id 공고 ID
 * @param companyName 회사 이름
 * @param positionTitle 채용 직무
 * @param deadlineDate 마감일
 */
public record JobPostingDeadlineDTO(Long id, String companyName, String positionTitle, LocalDate deadlineDate) {
}
