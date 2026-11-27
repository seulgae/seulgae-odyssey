package com.seulgae.odyssey.posting.dto;

import com.seulgae.odyssey.job.entity.JobApplicationStatus;
import jakarta.validation.constraints.NotNull;

/**
 * 공고에서 회사 지원 현황 등록 요청. 상태는 관심(INTERESTED) 또는 지원 완료(APPLIED)만 받는다.
 *
 * @param status (JobApplicationStatus) 등록할 상태
 * @author seulgae
 * @version 1.0, 채용 공고
 * @see com.seulgae.odyssey.posting.service.JobPostingService
 */
public record ApplyRequestDTO(@NotNull(message = "상태를 골라 주세요.") JobApplicationStatus status) {
}
