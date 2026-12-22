package com.seulgae.odyssey.job.dto;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** 선택한 지원 내역에 반영할 공고 정보. */
public record JobPostingUpdatesDTO(@NotEmpty List<@NotNull @Valid Update> updates) {

    /** 값이 있는 항목만 변경한다. */
    public record Update(
            @NotNull @Positive Long id,
            @Size(max = 200) String positionTitle,
            @Size(max = 50) String channel,
            LocalDate deadlineDate,
            @Size(max = 2000) String memo) {
    }
}
