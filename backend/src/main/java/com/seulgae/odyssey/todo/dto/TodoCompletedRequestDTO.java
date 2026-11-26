package com.seulgae.odyssey.todo.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 할 일 완료 / 완료 취소 요청.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.todo.controller.TodoController
 */
public record TodoCompletedRequestDTO(@NotNull(message = "완료 여부를 입력해 주세요.") Boolean completed) {
}
