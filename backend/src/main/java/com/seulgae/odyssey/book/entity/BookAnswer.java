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
 * 문제집 답안. 회원·문제당 한 행이며, 다시 풀면 덮어쓴다.
 * 서술형은 다시 제출하면 점수·피드백을 지우고 "채점 대기"로 돌아간다.
 *
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see "tb_odsy_book_answer"
 */
@Entity
@Table(name = "tb_odsy_book_answer")
public class BookAnswer extends BaseTimeEntity {

    /** 서술형 통과 점수. 이 점수 이상이면 correct = true (표시용) */
    public static final int PASS_SCORE = 60;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "answer_id")
    private Long id;

    @Column(name = "question_id", nullable = false, updatable = false)
    private Long questionId;

    @Column(name = "member_id", nullable = false, updatable = false)
    private Long memberId;

    @Column(name = "choice_no")
    private Integer choiceNo;

    @Column(name = "answer_text")
    private String answerText;

    @Column(name = "correct")
    private Boolean correct;

    @Column(name = "score")
    private Integer score;

    @Column(name = "feedback")
    private String feedback;

    @Column(name = "submitted_at", nullable = false)
    private OffsetDateTime submittedAt;

    @Column(name = "graded_at")
    private OffsetDateTime gradedAt;

    protected BookAnswer() {
    }

    public BookAnswer(Long questionId, Long memberId) {
        this.questionId = questionId;
        this.memberId = memberId;
    }

    /**
     * 객관식 답을 기록한다. 앱이 바로 채점한다.
     *
     * @param choiceNo (int) 고른 보기 번호 (1부터)
     * @param correct (boolean) 정답 여부
     */
    public void submitChoice(int choiceNo, boolean correct) {
        this.choiceNo = choiceNo;
        this.answerText = null;
        this.correct = correct;
        this.score = null;
        this.feedback = null;
        this.submittedAt = OffsetDateTime.now();
        this.gradedAt = this.submittedAt;
    }

    /**
     * 서술형 답을 기록한다. 이전 채점 결과는 지운다.
     *
     * @param text (String) 답안
     */
    public void submitText(String text) {
        this.choiceNo = null;
        this.answerText = text;
        this.correct = null;
        this.score = null;
        this.feedback = null;
        this.submittedAt = OffsetDateTime.now();
        this.gradedAt = null;
    }

    /**
     * GPT 채점 결과를 기록한다.
     *
     * @param score (int) 점수 (0~100)
     * @param feedback (String) 피드백
     */
    public void grade(int score, String feedback) {
        this.score = score;
        this.feedback = feedback;
        this.correct = score >= PASS_SCORE;
        this.gradedAt = OffsetDateTime.now();
    }

    /**
     * 서술형 답안이 채점을 기다리는지 확인한다.
     *
     * @return 답안이 있고 점수가 없으면 true
     */
    public boolean isPendingGrade() {
        return answerText != null && score == null;
    }

    public Long getId() {
        return id;
    }

    public Long getQuestionId() {
        return questionId;
    }

    public Long getMemberId() {
        return memberId;
    }

    public Integer getChoiceNo() {
        return choiceNo;
    }

    public String getAnswerText() {
        return answerText;
    }

    public Boolean getCorrect() {
        return correct;
    }

    public Integer getScore() {
        return score;
    }

    public String getFeedback() {
        return feedback;
    }
}
