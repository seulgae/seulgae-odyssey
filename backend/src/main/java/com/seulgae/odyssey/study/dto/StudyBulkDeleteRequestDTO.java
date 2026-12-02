package com.seulgae.odyssey.study.dto;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * 학습 진도 선택 삭제 요청. 문제집에 연결된 항목은 구독 취소로 처리한다.
 *
 * @param ids (List&lt;Long&gt;) 지울 학습 ID (내 것만 지워지고 나머지는 무시)
 * @author seulgae
 * @version 1.0, 학습 진도 선택 삭제·구독 취소
 * @see com.seulgae.odyssey.study.service.StudyService#deleteSelected(Long, List)
 */
public record StudyBulkDeleteRequestDTO(
        @NotEmpty(message = "지울 학습을 골라 주세요")
        @Size(max = 200, message = "한 번에 200개까지 지울 수 있습니다") List<@NotNull @Positive Long> ids) {
}
