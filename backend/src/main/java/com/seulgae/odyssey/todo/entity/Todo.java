package com.seulgae.odyssey.todo.entity;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import com.seulgae.odyssey.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 해야 할 일 엔티티.
 * 회원과는 연관관계 대신 member_id 값만 가진다. (조회 조건으로만 쓰고, 회원 엔티티를 함께 읽을 일이 없다)
 *
 * @author seulgae
 * @version 1.1, 보류·완료 내용·AI 피드백
 * @see "tb_odsy_todo"
 */
@Entity
@Table(name = "tb_odsy_todo")
public class Todo extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "todo_id")
    private Long id;

    @Column(name = "member_id", nullable = false, updatable = false)
    private Long memberId;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "memo", length = 2000)
    private String memo;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "development_assignment", nullable = false)
    private boolean developmentAssignment;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 10)
    private TodoPriority priority;

    @Column(name = "completed", nullable = false)
    private boolean completed;

    @Column(name = "completed_at")
    private OffsetDateTime completedAt;

    @Column(name = "held", nullable = false)
    private boolean held;

    @Column(name = "hold_reason", length = 500)
    private String holdReason;

    @Column(name = "held_at")
    private OffsetDateTime heldAt;

    @Column(name = "completion_note", length = 2000)
    private String completionNote;

    @Column(name = "ai_feedback")
    private String aiFeedback;

    @Column(name = "ai_feedback_at")
    private OffsetDateTime aiFeedbackAt;

    protected Todo() {
    }

    public Todo(Long memberId, String title, String memo, LocalDate dueDate, TodoPriority priority) {
        this.memberId = memberId;
        update(title, memo, dueDate, priority);
    }

    /**
     * 내용을 수정한다. 중요도가 없으면 MEDIUM 으로 둔다.
     *
     * @param title (String) 할 일
     * @param memo (String) 메모
     * @param dueDate (LocalDate) 마감일
     * @param priority (TodoPriority) 중요도
     */
    public void update(String title, String memo, LocalDate dueDate, TodoPriority priority) {
        this.title = title;
        this.memo = memo;
        this.dueDate = dueDate;
        this.priority = priority == null ? TodoPriority.MEDIUM : priority;
    }

    /**
     * 완료 여부를 바꾼다. 완료하면 시각을 기록하고 보류를 푼다. 완료 취소하면 시각을 지운다.
     *
     * @param completed (boolean) 완료 여부
     */
    public void changeCompleted(boolean completed) {
        if (this.completed == completed) {
            return;
        }
        this.completed = completed;
        this.completedAt = completed ? OffsetDateTime.now() : null;
        if (completed) {
            releaseHold();
        }
    }

    /**
     * 보류한다. 사유는 반드시 있어야 하고, 완료한 할 일은 보류할 수 없다.
     *
     * @param reason (String) 보류 사유
     * @exception IllegalArgumentException 완료한 할 일이거나 사유가 비었을 때
     */
    public void hold(String reason) {
        if (completed) {
            throw new IllegalArgumentException("완료한 할 일은 보류할 수 없습니다. 먼저 완료를 취소해 주세요.");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("보류 사유를 입력해 주세요.");
        }
        this.held = true;
        this.holdReason = reason.strip();
        this.heldAt = OffsetDateTime.now();
    }

    /**
     * 보류를 푼다. 사유도 지운다.
     */
    public void releaseHold() {
        this.held = false;
        this.holdReason = null;
        this.heldAt = null;
    }

    /**
     * 완료 내용을 적는다. 비어 있으면 지운다.
     *
     * @param note (String) 완료 내용
     * @exception IllegalArgumentException 완료하지 않은 할 일일 때
     */
    public void writeCompletionNote(String note) {
        if (!completed) {
            throw new IllegalArgumentException("완료한 할 일에만 완료 내용을 적을 수 있습니다.");
        }
        this.completionNote = note == null || note.isBlank() ? null : note.strip();
    }

    /**
     * AI 피드백을 저장한다.
     *
     * @param feedback (String) 피드백
     * @param now (OffsetDateTime) 저장 시각
     */
    public void saveAiFeedback(String feedback, OffsetDateTime now) {
        this.aiFeedback = feedback;
        this.aiFeedbackAt = now;
    }

    public boolean isHeld() {
        return held;
    }

    public String getHoldReason() {
        return holdReason;
    }

    public OffsetDateTime getHeldAt() {
        return heldAt;
    }

    public String getCompletionNote() {
        return completionNote;
    }

    public String getAiFeedback() {
        return aiFeedback;
    }

    public OffsetDateTime getAiFeedbackAt() {
        return aiFeedbackAt;
    }

    public Long getId() {
        return id;
    }

    public Long getMemberId() {
        return memberId;
    }

    public String getTitle() {
        return title;
    }

    public String getMemo() {
        return memo;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    /**
     * 개발 과제로 등록하고 기간 시작일을 설정한다.
     * @param startDate 시작일, 하루 일정이면 null
     */
    public void markDevelopmentAssignment(LocalDate startDate) {
        this.developmentAssignment = true;
        this.startDate = startDate;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public boolean isDevelopmentAssignment() {
        return developmentAssignment;
    }

    public TodoPriority getPriority() {
        return priority;
    }

    public boolean isCompleted() {
        return completed;
    }

    public OffsetDateTime getCompletedAt() {
        return completedAt;
    }
}
