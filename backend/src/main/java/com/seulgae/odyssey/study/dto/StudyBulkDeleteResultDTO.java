package com.seulgae.odyssey.study.dto;

/**
 * 학습 진도 선택 삭제 결과.
 *
 * @param deletedCount (int) 지운 학습 수 (구독 취소 포함)
 * @param unsubscribedCount (int) 그중 문제집 구독 취소 수
 * @author seulgae
 * @version 1.0, 학습 진도 선택 삭제·구독 취소
 * @see StudyBulkDeleteRequestDTO
 */
public record StudyBulkDeleteResultDTO(int deletedCount, int unsubscribedCount) {
}
