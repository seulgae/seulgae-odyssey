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
 * 문제집 메모. 채팅 메시지처럼 자유롭게 남기는 모르는 내용·질문이다. (회원별, 나만 봄)
 * 남길 때 보고 있던 챕터(와 문제)를 맥락으로 함께 저장해, AI 가 무엇을 묻는지 해석하게 한다.
 *
 * @author seulgae
 * @version 1.0, 문제집 메모
 * @see "tb_odsy_book_memo"
 */
@Entity
@Table(name = "tb_odsy_book_memo")
public class BookMemo extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "book_memo_id")
    private Long id;

    @Column(name = "book_id", nullable = false, updatable = false)
    private Long bookId;

    @Column(name = "member_id", nullable = false, updatable = false)
    private Long memberId;

    @Column(name = "chapter_seq", updatable = false)
    private Integer chapterSeq;

    @Column(name = "question_id", updatable = false)
    private Long questionId;

    @Column(name = "content", nullable = false, length = 2000, updatable = false)
    private String content;

    @Column(name = "explanation")
    private String explanation;

    @Column(name = "explained_at")
    private OffsetDateTime explainedAt;

    protected BookMemo() {
    }

    public BookMemo(Long bookId, Long memberId, Integer chapterSeq, Long questionId, String content) {
        this.bookId = bookId;
        this.memberId = memberId;
        this.chapterSeq = chapterSeq;
        this.questionId = questionId;
        this.content = content;
    }

    /**
     * AI 가 해석해 준 설명을 저장한다.
     *
     * @param explanation (String) 설명
     * @param now (OffsetDateTime) 저장 시각
     */
    public void explain(String explanation, OffsetDateTime now) {
        this.explanation = explanation;
        this.explainedAt = now;
    }

    /**
     * 아직 설명을 받지 않았는지.
     *
     * @return 설명이 없으면 true
     */
    public boolean isPending() {
        return explanation == null;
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

    public Integer getChapterSeq() {
        return chapterSeq;
    }

    public Long getQuestionId() {
        return questionId;
    }

    public String getContent() {
        return content;
    }

    public String getExplanation() {
        return explanation;
    }
}
