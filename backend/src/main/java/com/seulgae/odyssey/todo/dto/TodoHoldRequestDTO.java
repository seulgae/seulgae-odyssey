package com.seulgae.odyssey.todo.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 할 일 보류 / 보류 해제 요청.
 *
 * @param held (Boolean) 보류하면 true, 풀면 false
 * @param reason (String) 보류 사유 (보류할 때 필수, 500자 이하)
 * @author seulgae
 * @version 1.0, 보류·완료 내용·AI 피드백
 * @see com.seulgae.odyssey.todo.controller.TodoController
 */
public record TodoHoldRequestDTO(@NotNull(message = "보류 여부를 입력해 주세요.") Boolean held,
                                 @Size(max = 500, message = "보류 사유는 500자 이하여야 합니다.") String reason) {
}
