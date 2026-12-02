package com.seulgae.odyssey.book.entity;

import java.time.OffsetDateTime;

import com.seulgae.odyssey.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 문제집 오답 노트. 틀린 문제 하나에 대한 내 정리와 AI 보완이다. (회원별, 나만 봄)
 *
 * @author seulgae
 * @version 1.0, 문제집 오답 노트
 * @see "tb_odsy_book_wrong_note"
 */
@Entity
@Table(name = "tb_odsy_book_wrong_note")
public class BookWrongNote extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "wrong_note_id")
    private Long id;

    @Column(name = "book_id", nullable = false, updatable = false)
    private Long bookId;

    @Column(name = "member_id", nullable = false, updatable = false)
    private Long memberId;

    @Column(name = "question_id", nullable = false, updatable = false)
    private Long questionId;

    @Column(name = "note")
    private String note;

    @Column(name = "note_updated_at")
    private OffsetDateTime noteUpdatedAt;

    @Column(name = "ai_supplement")
    private String aiSupplement;

    @Column(name = "ai_supplemented_at")
    private OffsetDateTime aiSupplementedAt;

    protected BookWrongNote() {
    }

    public BookWrongNote(Long bookId, Long memberId, Long questionId) {
        this.bookId = bookId;
        this.memberId = memberId;
        this.questionId = questionId;
    }

    /**
     * 내 노트를 고쳐 쓴다. 비우면 지운다.
     *
     * @param note (String) 노트
     * @param now (OffsetDateTime) 고친 시각
     */
    public void writeNote(String note, OffsetDateTime now) {
        this.note = note == null || note.isBlank() ? null : note.strip();
        this.noteUpdatedAt = now;
    }

    /**
     * AI 보완을 저장한다.
     *
     * @param supplement (String) 보완 내용
     * @param now (OffsetDateTime) 저장 시각
     */
    public void supplement(String supplement, OffsetDateTime now) {
        this.aiSupplement = supplement;
        this.aiSupplementedAt = now;
    }

    /**
     * AI 보완을 (다시) 받아야 하는지. 보완이 없거나, 보완 뒤에 노트를 고쳤으면 true.
     *
     * @return 보완 대상이면 true
     */
    public boolean needsSupplement() {
        return aiSupplement == null || noteUpdatedAt != null && noteUpdatedAt.isAfter(aiSupplementedAt);
    }

    public Long getId() {
        return id;
    }

    public Long getBookId() {
        return bookId;
    }

    public Long getMemberId() {
        return memberId;
    }

    public Long getQuestionId() {
        return questionId;
    }

    public String getNote() {
        return note;
    }

    public String getAiSupplement() {
        return aiSupplement;
    }

    public OffsetDateTime getAiSupplementedAt() {
        return aiSupplementedAt;
    }
}
