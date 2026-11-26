package com.seulgae.odyssey.study.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 학습 항목 등록·수정 요청.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.study.controller.StudyController
 */
public record StudyRequestDTO(
        @NotBlank(message = "학습 이름을 입력해 주세요.")
        @Size(max = 200, message = "학습 이름은 200자 이하입니다.")
        String title,
        @Size(max = 50, message = "분류는 50자 이하입니다.")
        String category,
        @Size(max = 20, message = "단위는 20자 이하입니다.")
        String unit,
        @NotNull(message = "전체 분량을 입력해 주세요.")
        @Min(value = 1, message = "전체 분량은 1 이상이어야 합니다.")
        Integer totalAmount,
        @Min(value = 0, message = "진도는 0 이상이어야 합니다.")
        Integer currentAmount,
        LocalDate startDate,
        LocalDate targetDate,
        @Size(max = 2000, message = "메모는 2000자 이하입니다.")
        String memo) {

    /**
     * 진도가 비어 있으면 0 으로 본다.
     *
     * @return 현재 진도 (없으면 0)
     */
    public int currentAmountOrZero() {
        return currentAmount == null ? 0 : currentAmount;
    }
}
