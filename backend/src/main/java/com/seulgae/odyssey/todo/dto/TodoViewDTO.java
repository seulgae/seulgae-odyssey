package com.seulgae.odyssey.todo.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import com.seulgae.odyssey.todo.entity.Todo;
import com.seulgae.odyssey.todo.entity.TodoPriority;

/**
 * 할 일 응답.
 *
 * @param id (Long) 할 일 ID
 * @param title (String) 할 일
 * @param memo (String) 메모
 * @param dueDate (LocalDate) 마감일
 * @param priority (TodoPriority) 중요도
 * @param completed (boolean) 완료 여부
 * @param completedAt (OffsetDateTime) 완료 처리한 시각
 * @param createdAt (OffsetDateTime) 등록 시각
 * @param startDate (LocalDate) 개발 과제 시작일
 * @param developmentAssignment (boolean) 개발 과제인지
 * @param held (boolean) 보류 중인지
 * @param holdReason (String) 보류 사유
 * @param heldAt (OffsetDateTime) 보류한 시각
 * @param completionNote (String) 완료 내용
 * @param aiFeedback (String) AI 피드백
 * @author seulgae
 * @version 1.1, 보류·완료 내용·AI 피드백
 * @see com.seulgae.odyssey.todo.entity.Todo
 */
public record TodoViewDTO(Long id, String title, String memo, LocalDate dueDate, TodoPriority priority,
                          boolean completed, OffsetDateTime completedAt, OffsetDateTime createdAt,
                          LocalDate startDate, boolean developmentAssignment, boolean held, String holdReason,
                          OffsetDateTime heldAt, String completionNote, String aiFeedback) {

    /**
     * 엔티티를 응답 형식으로 바꾼다.
     *
     * @param todo (Todo) 할 일 엔티티
     * @return 할 일 응답
     */
    public static TodoViewDTO from(Todo todo) {
        return new TodoViewDTO(todo.getId(), todo.getTitle(), todo.getMemo(), todo.getDueDate(),
                todo.getPriority(), todo.isCompleted(), todo.getCompletedAt(), todo.getCreatedAt(),
                todo.getStartDate(), todo.isDevelopmentAssignment(), todo.isHeld(), todo.getHoldReason(),
                todo.getHeldAt(), todo.getCompletionNote(), todo.getAiFeedback());
    }
}
