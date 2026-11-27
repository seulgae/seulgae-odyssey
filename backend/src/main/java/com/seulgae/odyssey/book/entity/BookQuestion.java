package com.seulgae.odyssey.book.entity;

import java.util.List;

import com.seulgae.odyssey.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.ColumnTransformer;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * 문제집 문제. 객관식은 보기·정답 번호, 서술형은 모범답안·채점 기준을 갖는다.
 * 보기·채점 기준은 jsonb 컬럼에 JSON 문자열 배열로 저장한다.
 *
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see "tb_odsy_book_question"
 */
@Entity
@Table(name = "tb_odsy_book_question")
public class BookQuestion extends BaseTimeEntity {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {
    };

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "question_id")
    private Long id;

    @Column(name = "book_id", nullable = false, updatable = false)
    private Long bookId;

    @Column(name = "chapter_id", nullable = false, updatable = false)
    private Long chapterId;

    @Column(name = "seq", nullable = false, updatable = false)
    private int seq;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 10)
    private QuestionType type;

    @Column(name = "question", nullable = false)
    private String question;

    @ColumnTransformer(write = "?::jsonb")
    @Column(name = "options", columnDefinition = "jsonb")
    private String optionsJson;

    @Column(name = "answer_no")
    private Integer answerNo;

    @Column(name = "model_answer")
    private String modelAnswer;

    @ColumnTransformer(write = "?::jsonb")
    @Column(name = "criteria", columnDefinition = "jsonb")
    private String criteriaJson;

    @Column(name = "explanation")
    private String explanation;

    protected BookQuestion() {
    }

    public BookQuestion(Long bookId, Long chapterId, int seq, QuestionType type, String question,
                        List<String> options, Integer answerNo, String modelAnswer, List<String> criteria,
                        String explanation) {
        this.bookId = bookId;
        this.chapterId = chapterId;
        this.seq = seq;
        this.type = type;
        this.question = question;
        this.optionsJson = toJson(options);
        this.answerNo = answerNo;
        this.modelAnswer = modelAnswer;
        this.criteriaJson = toJson(criteria);
        this.explanation = explanation;
    }

    /**
     * 객관식 보기를 돌려준다.
     *
     * @return 보기 목록 (서술형이면 빈 목록)
     */
    public List<String> options() {
        return fromJson(optionsJson);
    }

    /**
     * 서술형 채점 기준을 돌려준다.
     *
     * @return 채점 기준 목록 (없으면 빈 목록)
     */
    public List<String> criteria() {
        return fromJson(criteriaJson);
    }

    /**
     * 객관식 답이 맞았는지 확인한다.
     *
     * @param choiceNo (int) 고른 보기 번호 (1부터)
     * @return 정답이면 true
     */
    public boolean isCorrectChoice(int choiceNo) {
        return answerNo != null && answerNo == choiceNo;
    }

    private static String toJson(List<String> values) {
        return values == null || values.isEmpty() ? null : JSON.writeValueAsString(values);
    }

    private static List<String> fromJson(String json) {
        return json == null || json.isBlank() ? List.of() : JSON.readValue(json, STRING_LIST);
    }

    public Long getId() {
        return id;
    }

    public Long getBookId() {
        return bookId;
    }

    public Long getChapterId() {
        return chapterId;
    }

    public int getSeq() {
        return seq;
    }

    public QuestionType getType() {
        return type;
    }

    public String getQuestion() {
        return question;
    }

    public Integer getAnswerNo() {
        return answerNo;
    }

    public String getModelAnswer() {
        return modelAnswer;
    }

    public String getExplanation() {
        return explanation;
    }
}
