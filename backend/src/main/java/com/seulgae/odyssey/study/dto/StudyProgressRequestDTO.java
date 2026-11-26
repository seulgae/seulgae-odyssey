package com.seulgae.odyssey.study.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 진도만 변경하는 요청 (모바일 +1 / -1 버튼).
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.study.controller.StudyController
 */
public record StudyProgressRequestDTO(
        @NotNull(message = "진도를 입력해 주세요.")
        @Min(value = 0, message = "진도는 0 이상이어야 합니다.")
        Integer currentAmount) {
}
