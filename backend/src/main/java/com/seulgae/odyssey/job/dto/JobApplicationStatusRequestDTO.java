package com.seulgae.odyssey.job.dto;

import com.seulgae.odyssey.job.entity.JobApplicationStatus;
import jakarta.validation.constraints.NotNull;

/**
 * 진행 단계만 변경하는 요청.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.job.controller.JobApplicationController
 */
public record JobApplicationStatusRequestDTO(
        @NotNull(message = "진행 단계를 선택해 주세요.") JobApplicationStatus status) {
}
