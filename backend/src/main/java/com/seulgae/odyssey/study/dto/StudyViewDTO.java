package com.seulgae.odyssey.study.dto;

import java.time.LocalDate;

import com.seulgae.odyssey.study.entity.Study;
import com.seulgae.odyssey.study.entity.StudyStatus;

/**
 * 학습 항목 응답. progressPercent / status 는 서버에서 계산해 내려준다.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.study.entity.Study
 */
public record StudyViewDTO(Long id, String title, String category, String unit, int totalAmount,
                           int currentAmount, int progressPercent, StudyStatus status,
                           LocalDate startDate, LocalDate targetDate, String memo) {

    /**
     * 엔티티를 응답 형식으로 바꾼다. 진행률과 상태를 함께 계산한다.
     *
     * @param study (Study) 학습 엔티티
     * @return 학습 응답
     */
    public static StudyViewDTO from(Study study) {
        return new StudyViewDTO(study.getId(), study.getTitle(), study.getCategory(), study.getUnit(),
                study.getTotalAmount(), study.getCurrentAmount(), study.progressPercent(), study.status(),
                study.getStartDate(), study.getTargetDate(), study.getMemo());
    }
}
