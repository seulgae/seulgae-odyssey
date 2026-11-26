package com.seulgae.odyssey.study.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** 진도만 변경하는 요청 */
public record StudyProgressRequestDTO(
        @NotNull(message = "진도를 입력해 주세요.")
        @Min(value = 0, message = "진도는 0 이상이어야 합니다.")
        Integer currentAmount) {
}
