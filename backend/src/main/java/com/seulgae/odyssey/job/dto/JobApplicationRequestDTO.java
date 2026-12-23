package com.seulgae.odyssey.job.dto;

import java.time.LocalDate;

import com.seulgae.odyssey.job.entity.JobApplicationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 지원 현황 등록·수정 요청.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.job.controller.JobApplicationController
 */
public record JobApplicationRequestDTO(
        @NotBlank(message = "회사 이름을 입력해 주세요.")
        @Size(max = 100, message = "회사 이름은 100자 이하입니다.")
        String companyName,
        @Size(max = 200, message = "포지션은 200자 이하입니다.")
        String positionTitle,
        JobApplicationStatus status,
        @Size(max = 50, message = "지원 경로는 50자 이하입니다.")
        String channel,
        @Size(max = 500, message = "공고 주소는 500자 이하입니다.")
        @Pattern(regexp = "^$|^https?://.+", message = "공고 주소는 http:// 또는 https:// 로 시작해야 합니다.")
        String postingUrl,
        LocalDate appliedDate,
        LocalDate deadlineDate,
        Boolean resumeViewed,
        LocalDate resumeViewedDate,
        @Size(max = 2000, message = "메모는 2000자 이하입니다.")
        String memo) {
}
