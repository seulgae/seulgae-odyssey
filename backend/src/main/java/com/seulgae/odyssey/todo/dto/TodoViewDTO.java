package com.seulgae.odyssey.todo.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import com.seulgae.odyssey.todo.entity.Todo;
import com.seulgae.odyssey.todo.entity.TodoPriority;

/**
 * 할 일 응답.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.todo.entity.Todo
 */
public record TodoViewDTO(Long id, String title, String memo, LocalDate dueDate, TodoPriority priority,
                          boolean completed, OffsetDateTime completedAt, OffsetDateTime createdAt,
                          LocalDate startDate, boolean developmentAssignment) {

    /**
     * 엔티티를 응답 형식으로 바꾼다.
     *
     * @param todo (Todo) 할 일 엔티티
     * @return 할 일 응답
     */
    public static TodoViewDTO from(Todo todo) {
        return new TodoViewDTO(todo.getId(), todo.getTitle(), todo.getMemo(), todo.getDueDate(),
                todo.getPriority(), todo.isCompleted(), todo.getCompletedAt(), todo.getCreatedAt(),
                todo.getStartDate(), todo.isDevelopmentAssignment());
    }
}
