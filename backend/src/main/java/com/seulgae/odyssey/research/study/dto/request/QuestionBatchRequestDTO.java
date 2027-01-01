package com.seulgae.odyssey.research.study.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 한 글에 문제 여러 개를 한 번에 저장하는 요청이다. 하나라도 틀리면 아무것도 저장하지 않는다.
 *
 * @param questions 문제 목록(1~50개)
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see QuestionRequestDTO
 */
public record QuestionBatchRequestDTO(@NotNull @Size(min = 1, max = 50) List<QuestionRequestDTO> questions) {
}
