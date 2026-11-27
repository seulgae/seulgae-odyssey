package com.seulgae.odyssey.book.entity;

import com.seulgae.odyssey.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 문제집 구독. 구독하면 학습 진도(study) 한 행이 함께 생기고, 구독을 취소하면 함께 지워진다.
 *
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see "tb_odsy_book_subscription"
 */
@Entity
@Table(name = "tb_odsy_book_subscription")
public class BookSubscription extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "subscription_id")
    private Long id;

    @Column(name = "book_id", nullable = false, updatable = false)
    private Long bookId;

    @Column(name = "member_id", nullable = false, updatable = false)
    private Long memberId;

    @Column(name = "study_id", nullable = false, updatable = false)
    private Long studyId;

    protected BookSubscription() {
    }

    public BookSubscription(Long bookId, Long memberId, Long studyId) {
        this.bookId = bookId;
        this.memberId = memberId;
        this.studyId = studyId;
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

    public Long getStudyId() {
        return studyId;
    }
}
