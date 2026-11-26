package com.seulgae.odyssey.todo.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import com.seulgae.odyssey.todo.entity.Todo;
import com.seulgae.odyssey.todo.entity.TodoPriority;

/** 할 일 응답 */
public record TodoViewDTO(Long id, String title, String memo, LocalDate dueDate, TodoPriority priority,
                          boolean completed, OffsetDateTime completedAt, OffsetDateTime createdAt) {

    public static TodoViewDTO from(Todo todo) {
        return new TodoViewDTO(todo.getId(), todo.getTitle(), todo.getMemo(), todo.getDueDate(),
                todo.getPriority(), todo.isCompleted(), todo.getCompletedAt(), todo.getCreatedAt());
    }
}
