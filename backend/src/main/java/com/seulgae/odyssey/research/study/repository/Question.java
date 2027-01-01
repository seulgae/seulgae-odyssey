package com.seulgae.odyssey.research.study.repository;

import com.seulgae.odyssey.research.study.service.ReviewSchedule;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * 학습실 문제(tb_lab_question) 엔티티이다. 내용과 함께 복습 상태(단계·다음 복습일·오답 노트)를 가진다.
 *
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see QuestionRepository
 */
@Entity
@Table(name = "tb_lab_question", schema = "tech_lab")
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "post_id", nullable = false, updatable = false)
    private Long postId;

    @Column(nullable = false, length = 10)
    private String type;

    @Column(nullable = false, length = 10)
    private String difficulty;

    @Column(nullable = false, columnDefinition = "text")
    private String question;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<String> choices;

    @Column(name = "answer_index")
    private Integer answerIndex;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "choice_explanations", columnDefinition = "jsonb")
    private List<String> choiceExplanations;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "accepted_answers", columnDefinition = "jsonb")
    private List<String> acceptedAnswers;

    @Column(name = "model_answer", columnDefinition = "text")
    private String modelAnswer;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<String> rubric;

    @Column(nullable = false, columnDefinition = "text")
    private String explanation;

    @Column(name = "source_quote", columnDefinition = "text")
    private String sourceQuote;

    @Column(name = "source_block_index")
    private Integer sourceBlockIndex;

    @Column(name = "post_checked_at", nullable = false)
    private OffsetDateTime postCheckedAt;

    @Column(nullable = false)
    private boolean hidden;

    @Column(name = "review_stage", nullable = false)
    private int reviewStage;

    @Column(name = "next_review_on")
    private LocalDate nextReviewOn;

    @Column(name = "in_wrong_note", nullable = false)
    private boolean inWrongNote;

    @Column(name = "correct_streak", nullable = false)
    private int correctStreak;

    @Column(name = "last_result", length = 10)
    private String lastResult;

    @Column(name = "last_attempted_at")
    private OffsetDateTime lastAttemptedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    /** JPA 용 기본 생성자 */
    protected Question() {
    }

    /**
     * 새 문제를 만든다. 아직 풀지 않은 0단계로 시작하고, 만든 시각을 글 확인 시각으로 본다.
     *
     * @param postId 출처 글 식별자
     * @param content 검사를 마친 내용
     * @param now 지금 시각
     */
    public Question(Long postId, QuestionContent content, OffsetDateTime now) {
        this.postId = postId;
        this.createdAt = now;
        replaceContent(content, now);
    }

    /**
     * 내용을 통째로 바꾼다. 고친 사람이 글과 맞춰 봤다고 보고 확인 시각도 지금으로 바꾼다. 복습 상태는 그대로다.
     *
     * @param content 검사를 마친 내용
     * @param now 지금 시각
     */
    public void replaceContent(QuestionContent content, OffsetDateTime now) {
        this.type = content.type();
        this.difficulty = content.difficulty();
        this.question = content.question();
        this.choices = content.choices();
        this.answerIndex = content.answerIndex();
        this.choiceExplanations = content.choiceExplanations();
        this.acceptedAnswers = content.acceptedAnswers();
        this.modelAnswer = content.modelAnswer();
        this.rubric = content.rubric();
        this.explanation = content.explanation();
        this.sourceQuote = content.sourceQuote();
        this.sourceBlockIndex = content.sourceBlockIndex();
        this.postCheckedAt = now;
        this.updatedAt = now;
    }

    /**
     * 숨기거나 다시 보이게 한다.
     *
     * @param hidden 숨기면 true
     */
    public void hide(boolean hidden) {
        this.hidden = hidden;
    }

    /** 오답 노트에서 뺀다(복습 일정은 그대로). */
    public void removeFromWrongNote() {
        this.inWrongNote = false;
    }

    /**
     * 글이 바뀐 뒤에도 문제가 맞다고 확인한다.
     *
     * @param now 지금 시각
     */
    public void markChecked(OffsetDateTime now) {
        this.postCheckedAt = now;
    }

    /**
     * 풀이 결과로 계산한 새 복습 상태를 적용한다.
     *
     * @param state 새 복습 상태
     * @param result 풀이 결과
     * @param now 푼 시각
     */
    public void applyReview(ReviewSchedule.State state, AttemptResult result, OffsetDateTime now) {
        this.reviewStage = state.stage();
        this.nextReviewOn = state.nextReviewOn();
        this.inWrongNote = state.inWrongNote();
        this.correctStreak = state.correctStreak();
        this.lastResult = result.code();
        this.lastAttemptedAt = now;
    }

    /**
     * 지금 복습 상태를 반환한다.
     *
     * @return 복습 상태
     */
    public ReviewSchedule.State reviewState() {
        return new ReviewSchedule.State(reviewStage, nextReviewOn, inWrongNote, correctStreak);
    }

    /** @return 문제 식별자 */
    public Long getId() { return id; }

    /** @return 출처 글 식별자 */
    public Long getPostId() { return postId; }

    /** @return 유형 */
    public String getType() { return type; }

    /** @return 난이도 */
    public String getDifficulty() { return difficulty; }

    /** @return 문제 */
    public String getQuestion() { return question; }

    /** @return 객관식 보기 */
    public List<String> getChoices() { return choices; }

    /** @return 객관식 정답 번호(0부터) */
    public Integer getAnswerIndex() { return answerIndex; }

    /** @return 객관식 보기별 해설 */
    public List<String> getChoiceExplanations() { return choiceExplanations; }

    /** @return 단답형 인정 답 */
    public List<String> getAcceptedAnswers() { return acceptedAnswers; }

    /** @return 서술형 모범 답안 */
    public String getModelAnswer() { return modelAnswer; }

    /** @return 서술형 채점 기준 */
    public List<String> getRubric() { return rubric; }

    /** @return 해설 */
    public String getExplanation() { return explanation; }

    /** @return 근거 문장 */
    public String getSourceQuote() { return sourceQuote; }

    /** @return 근거 본문 블록 번호 */
    public Integer getSourceBlockIndex() { return sourceBlockIndex; }

    /** @return 글과 맞춰 본 마지막 시각 */
    public OffsetDateTime getPostCheckedAt() { return postCheckedAt; }

    /** @return 숨김이면 true */
    public boolean isHidden() { return hidden; }

    /** @return 복습 단계 */
    public int getReviewStage() { return reviewStage; }

    /** @return 다음 복습일 */
    public LocalDate getNextReviewOn() { return nextReviewOn; }

    /** @return 오답 노트에 있으면 true */
    public boolean isInWrongNote() { return inWrongNote; }

    /** @return 연속 정답 수 */
    public int getCorrectStreak() { return correctStreak; }

    /** @return 마지막 결과 코드 */
    public String getLastResult() { return lastResult; }

    /** @return 마지막으로 푼 시각 */
    public OffsetDateTime getLastAttemptedAt() { return lastAttemptedAt; }

    /** @return 만든 시각 */
    public OffsetDateTime getCreatedAt() { return createdAt; }

    /** @return 내용·상태를 마지막으로 바꾼 시각 */
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
