package com.seulgae.odyssey.study.dto;

import java.time.LocalDate;

import com.seulgae.odyssey.study.entity.Study;
import com.seulgae.odyssey.study.entity.StudyStatus;

/**
 * 학습 항목 응답. progressPercent / status 는 서버에서 계산해 내려준다.
 * 문제집을 구독해 생긴 항목이면 bookId 가 있고, 진도는 문제를 풀 때 자동으로 바뀐다.
 *
 * @author seulgae
 * @version 1.1, 문제집 연결(bookId) 추가
 * @see com.seulgae.odyssey.study.entity.Study
 */
public record StudyViewDTO(Long id, String title, String category, String unit, int totalAmount,
                           int currentAmount, int progressPercent, StudyStatus status,
                           LocalDate startDate, LocalDate targetDate, String memo, Long bookId) {

    /**
     * 엔티티를 응답 형식으로 바꾼다. 진행률과 상태를 함께 계산한다. (문제집 연결 없음)
     *
     * @param study (Study) 학습 엔티티
     * @return 학습 응답
     */
    public static StudyViewDTO from(Study study) {
        return from(study, null);
    }

    /**
     * 엔티티를 응답 형식으로 바꾼다.
     *
     * @param study (Study) 학습 엔티티
     * @param bookId (Long) 연결된 문제집 ID (일반 학습이면 null)
     * @return 학습 응답
     */
    public static StudyViewDTO from(Study study, Long bookId) {
        return new StudyViewDTO(study.getId(), study.getTitle(), study.getCategory(), study.getUnit(),
                study.getTotalAmount(), study.getCurrentAmount(), study.progressPercent(), study.status(),
                study.getStartDate(), study.getTargetDate(), study.getMemo(), bookId);
    }
}
