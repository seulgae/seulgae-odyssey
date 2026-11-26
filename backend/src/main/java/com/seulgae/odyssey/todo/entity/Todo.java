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
 * 해야 할 일 (tb_odsy_todo)
 * 회원과는 연관관계 대신 member_id 값만 가진다. (조회 조건으로만 쓰고, 회원 엔티티를 함께 읽을 일이 없다)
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

    public void update(String title, String memo, LocalDate dueDate, TodoPriority priority) {
        this.title = title;
        this.memo = memo;
        this.dueDate = dueDate;
        this.priority = priority == null ? TodoPriority.MEDIUM : priority;
    }

    /** 완료 처리 시각을 함께 기록하고, 완료 취소 시 지운다. */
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
