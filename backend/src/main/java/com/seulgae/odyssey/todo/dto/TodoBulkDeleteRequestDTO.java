package com.seulgae.odyssey.todo.dto;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * 사용자가 삭제 대상으로 선택한 할 일 ID를 받는다.
 *
 * @author seulgae
 * @version 1.0, 선택 삭제 요청 추가
 * @see com.seulgae.odyssey.todo.controller.TodoController
 * @param ids 삭제 대상 할 일 ID 목록
 */
public record TodoBulkDeleteRequestDTO(@NotEmpty List<@NotNull @Positive Long> ids) {
}
