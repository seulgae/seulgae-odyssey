package com.seulgae.odyssey.todo.dto;

import java.time.LocalDate;

import com.seulgae.odyssey.todo.entity.TodoPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 할 일 등록·수정 요청.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.todo.controller.TodoController
 */
public record TodoRequestDTO(
        @NotBlank(message = "할 일을 입력해 주세요.")
        @Size(max = 200, message = "할 일은 200자 이하입니다.")
        String title,
        @Size(max = 2000, message = "메모는 2000자 이하입니다.")
        String memo,
        LocalDate dueDate,
        TodoPriority priority) {
}
