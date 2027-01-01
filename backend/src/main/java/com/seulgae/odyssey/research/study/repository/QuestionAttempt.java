package com.seulgae.odyssey.research.study.repository;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

/**
 * 풀이 기록(tb_lab_question_attempt) 엔티티이다. 풀 때마다 한 행을 남기고 고치지 않는다.
 *
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see QuestionAttemptRepository
 */
@Entity
@Table(name = "tb_lab_question_attempt", schema = "tech_lab")
public class QuestionAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "question_id", nullable = false, updatable = false)
    private Long questionId;

    @Column(nullable = false, length = 10, updatable = false)
    private String result;

    @Column(nullable = false, columnDefinition = "text", updatable = false)
    private String answer;

    @Column(name = "attempted_at", nullable = false, updatable = false)
    private OffsetDateTime attemptedAt;

    /** JPA 용 기본 생성자 */
    protected QuestionAttempt() {
    }

    /**
     * 풀이 기록을 만든다.
     *
     * @param questionId 문제 식별자
     * @param result 결과 코드
     * @param answer 낸 답
     * @param attemptedAt 푼 시각
     */
    public QuestionAttempt(Long questionId, String result, String answer, OffsetDateTime attemptedAt) {
        this.questionId = questionId;
        this.result = result;
        this.answer = answer;
        this.attemptedAt = attemptedAt;
    }

    /** @return 기록 식별자 */
    public Long getId() { return id; }

    /** @return 문제 식별자 */
    public Long getQuestionId() { return questionId; }

    /** @return 결과 코드 */
    public String getResult() { return result; }

    /** @return 낸 답 */
    public String getAnswer() { return answer; }

    /** @return 푼 시각 */
    public OffsetDateTime getAttemptedAt() { return attemptedAt; }
}
