package com.seulgae.odyssey.todo.dto;

import jakarta.validation.constraints.NotNull;

/** 완료 / 완료 취소 요청 */
public record TodoCompletedRequestDTO(@NotNull(message = "완료 여부를 입력해 주세요.") Boolean completed) {
}
