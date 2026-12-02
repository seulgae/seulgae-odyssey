package com.seulgae.odyssey.incident.entity;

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
 * 장애 과제. 코딩 AI 가 실습 저장소에 장애를 심고 준 민원 티켓, 봉인된 정답, 내 장애 보고서, 검증 결과를 가진다.
 * 개발 과제(할 일) 한 건과 1:1 로 붙는다.
 *
 * @author seulgae
 * @version 1.1, 바탕이 된 개발 과제 연결
 * @see "tb_odsy_dev_incident"
 */
@Entity
@Table(name = "tb_odsy_dev_incident")
public class DevIncident extends BaseTimeEntity {

    /** 공개할 수 있는 힌트 수 */
    public static final int MAX_HINTS = 3;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "incident_id")
    private Long id;

    @Column(name = "todo_id", nullable = false, updatable = false)
    private Long todoId;

    @Column(name = "member_id", nullable = false, updatable = false)
    private Long memberId;

    // 바탕이 된 개발 과제 (없으면 null, 원본을 지우면 DB 가 null 로 바꾼다)
    @Column(name = "source_todo_id", updatable = false)
    private Long sourceTodoId;

    @Enumerated(EnumType.STRING)
    @Column(name = "incident_type", nullable = false, length = 30, updatable = false)
    private IncidentType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty", nullable = false, length = 10, updatable = false)
    private IncidentDifficulty difficulty;

    @Column(name = "title", nullable = false, length = 200, updatable = false)
    private String title;

    @Column(name = "branch", nullable = false, length = 200, updatable = false)
    private String branch;

    @Column(name = "commit_hash", nullable = false, length = 64, updatable = false)
    private String commitHash;

    @Column(name = "complaint", nullable = false, updatable = false)
    private String complaint;

    @Column(name = "feature", nullable = false, updatable = false)
    private String feature;

    // JSON 문자열 배열
    @Column(name = "reproduce", nullable = false, updatable = false)
    private String reproduceJson;

    @Column(name = "data_setup", nullable = false, updatable = false)
    private String dataSetup;

    @Column(name = "target", nullable = false, updatable = false)
    private String target;

    // JSON 문자열 배열
    @Column(name = "checklist", nullable = false, updatable = false)
    private String checklistJson;

    @Column(name = "symptom_test", nullable = false, updatable = false)
    private String symptomTest;

    @Column(name = "answer_json", nullable = false, updatable = false)
    private String answerJson;

    @Column(name = "hints_opened", nullable = false)
    private int hintsOpened;

    @Enumerated(EnumType.STRING)
    @Column(name = "stage", nullable = false, length = 20)
    private IncidentStage stage = IncidentStage.RECEIVED;

    @Column(name = "report_symptom")
    private String reportSymptom;

    @Column(name = "report_cause")
    private String reportCause;

    @Column(name = "report_fix")
    private String reportFix;

    @Column(name = "report_measure")
    private String reportMeasure;

    @Column(name = "verdict", length = 10)
    private String verdict;

    @Column(name = "verification")
    private String verification;

    @Column(name = "verified_at")
    private OffsetDateTime verifiedAt;

    protected DevIncident() {
    }

    /**
     * 민원 티켓으로 장애 과제를 만든다.
     *
     * @param todoId (Long) 붙일 개발 과제(할 일) ID
     * @param memberId (Long) 회원 ID
     * @param type (IncidentType) 유형
     * @param difficulty (IncidentDifficulty) 난이도
     * @param ticket (IncidentTicket) 검사를 마친 티켓
     * @param reproduceJson (String) 재현 순서 JSON 배열
     * @param checklistJson (String) 확인 항목 JSON 배열
     * @param sourceTodoId (Long) 바탕이 된 개발 과제 ID (없으면 null)
     */
    public DevIncident(Long todoId, Long memberId, IncidentType type, IncidentDifficulty difficulty,
                       IncidentTicket ticket, String reproduceJson, String checklistJson, Long sourceTodoId) {
        this.todoId = todoId;
        this.memberId = memberId;
        this.sourceTodoId = sourceTodoId;
        this.type = type;
        this.difficulty = difficulty;
        this.title = ticket.title();
        this.branch = ticket.branch();
        this.commitHash = ticket.commit();
        this.complaint = ticket.complaint();
        this.feature = ticket.feature();
        this.reproduceJson = reproduceJson;
        this.dataSetup = ticket.dataSetup();
        this.target = ticket.target();
        this.checklistJson = checklistJson;
        this.symptomTest = ticket.symptomTest();
        this.answerJson = ticket.answerJson();
    }

    /**
     * 처리 단계를 옮긴다. 완료는 검증 통과로만 되므로 여기서는 고를 수 없다.
     *
     * @param next (IncidentStage) 옮길 단계
     * @exception IllegalArgumentException 완료로 옮기려 하거나 이미 완료됐을 때
     */
    public void moveTo(IncidentStage next) {
        if (next == IncidentStage.DONE || stage == IncidentStage.DONE) {
            throw new IllegalArgumentException("완료는 검증을 통과해야 합니다.");
        }
        this.stage = next;
    }

    /**
     * 힌트를 하나 더 연다.
     *
     * @return 열린 힌트 수
     * @exception IllegalStateException 이미 모두 열었을 때
     */
    public int openHint() {
        if (hintsOpened >= MAX_HINTS) {
            throw new IllegalStateException("힌트를 모두 열었습니다.");
        }
        return ++hintsOpened;
    }

    /**
     * 장애 보고서를 고쳐 쓴다. 빈 값은 지운다.
     *
     * @param symptom (String) 현상
     * @param cause (String) 원인
     * @param fix (String) 조치
     * @param measure (String) 전후 수치
     */
    public void writeReport(String symptom, String cause, String fix, String measure) {
        this.reportSymptom = blankToNull(symptom);
        this.reportCause = blankToNull(cause);
        this.reportFix = blankToNull(fix);
        this.reportMeasure = blankToNull(measure);
    }

    /**
     * 검증 결과를 저장한다. 통과면 완료, 보완이면 조치 단계로 돌아간다.
     *
     * @param passed (boolean) 통과했는지
     * @param resultJson (String) 검증 결과 JSON
     * @param now (OffsetDateTime) 저장 시각
     */
    public void recordVerification(boolean passed, String resultJson, OffsetDateTime now) {
        this.verdict = passed ? "PASS" : "REWORK";
        this.verification = resultJson;
        this.verifiedAt = now;
        this.stage = passed ? IncidentStage.DONE : IncidentStage.FIXED;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    public Long getId() {
        return id;
    }

    public Long getTodoId() {
        return todoId;
    }

    public Long getMemberId() {
        return memberId;
    }

    public Long getSourceTodoId() {
        return sourceTodoId;
    }

    public IncidentType getType() {
        return type;
    }

    public IncidentDifficulty getDifficulty() {
        return difficulty;
    }

    public String getTitle() {
        return title;
    }

    public String getBranch() {
        return branch;
    }

    public String getCommitHash() {
        return commitHash;
    }

    public String getComplaint() {
        return complaint;
    }

    public String getFeature() {
        return feature;
    }

    public String getReproduceJson() {
        return reproduceJson;
    }

    public String getDataSetup() {
        return dataSetup;
    }

    public String getTarget() {
        return target;
    }

    public String getChecklistJson() {
        return checklistJson;
    }

    public String getSymptomTest() {
        return symptomTest;
    }

    public String getAnswerJson() {
        return answerJson;
    }

    public int getHintsOpened() {
        return hintsOpened;
    }

    public IncidentStage getStage() {
        return stage;
    }

    public String getReportSymptom() {
        return reportSymptom;
    }

    public String getReportCause() {
        return reportCause;
    }

    public String getReportFix() {
        return reportFix;
    }

    public String getReportMeasure() {
        return reportMeasure;
    }

    public String getVerdict() {
        return verdict;
    }

    public String getVerification() {
        return verification;
    }

    public OffsetDateTime getVerifiedAt() {
        return verifiedAt;
    }
}
