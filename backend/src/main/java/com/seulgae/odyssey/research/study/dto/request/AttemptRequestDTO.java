package com.seulgae.odyssey.research.study.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 문제 한 번 풀이 기록 요청이다.
 *
 * @param result 결과(correct, partial, wrong)
 * @param answer 낸 답(객관식은 고른 보기 번호 0부터)
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see com.seulgae.odyssey.research.study.repository.AttemptResult
 */
public record AttemptRequestDTO(@NotNull String result, @NotNull @Size(max = 20000) String answer) {
}
