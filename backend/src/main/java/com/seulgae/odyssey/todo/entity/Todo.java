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
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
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
     * 완료 여부를 바꾼다. 완료하면 시각을 기록하고, 완료 취소하면 지운다.
     *
     * @param completed (boolean) 완료 여부
     */
    public void changeCompleted(boolean completed) {
        if (this.completed == completed) {
            return;
        }
        this.completed = completed;
        this.completedAt = completed ? OffsetDateTime.now() : null;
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
