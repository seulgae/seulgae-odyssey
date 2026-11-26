package com.seulgae.odyssey.study.dto;

import java.time.LocalDate;

import com.seulgae.odyssey.study.entity.Study;
import com.seulgae.odyssey.study.entity.StudyStatus;

/** 학습 항목 응답. progressPercent / status 는 서버에서 계산해 내려준다. */
public record StudyViewDTO(Long id, String title, String category, String unit, int totalAmount,
                           int currentAmount, int progressPercent, StudyStatus status,
                           LocalDate startDate, LocalDate targetDate, String memo) {

    public static StudyViewDTO from(Study study) {
        return new StudyViewDTO(study.getId(), study.getTitle(), study.getCategory(), study.getUnit(),
                study.getTotalAmount(), study.getCurrentAmount(), study.progressPercent(), study.status(),
                study.getStartDate(), study.getTargetDate(), study.getMemo());
    }
}
