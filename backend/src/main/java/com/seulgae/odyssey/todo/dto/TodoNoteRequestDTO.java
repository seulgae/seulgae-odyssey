package com.seulgae.odyssey.todo.dto;

import jakarta.validation.constraints.Size;

/**
 * 완료 내용 저장 요청. 비우면 지운다.
 *
 * @param note (String) 완료 내용 (2000자 이하)
 * @author seulgae
 * @version 1.0, 보류·완료 내용·AI 피드백
 * @see com.seulgae.odyssey.todo.controller.TodoController
 */
public record TodoNoteRequestDTO(@Size(max = 2000, message = "완료 내용은 2000자 이하여야 합니다.") String note) {
}
