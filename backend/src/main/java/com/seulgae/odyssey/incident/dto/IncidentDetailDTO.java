package com.seulgae.odyssey.incident.dto;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 장애 과제 상세. 정답은 봉인돼 있어 연 힌트만 보내고, 검증을 통과하면 해설(answer)을 함께 보낸다.
 *
 * @param id (Long) 장애 과제 ID
 * @param todoId (Long) 붙은 개발 과제(할 일) ID
 * @param sourceTodoId (Long) 바탕이 된 개발 과제 ID (없으면 null)
 * @param sourceTitle (String) 바탕이 된 개발 과제 제목
 * @param type (String) 유형 코드
 * @param typeLabel (String) 유형 이름
 * @param difficulty (String) 난이도 코드
 * @param difficultyLabel (String) 난이도 이름
 * @param title (String) 티켓 제목
 * @param branch (String) 장애를 심은 브랜치
 * @param commit (String) 장애를 심은 커밋
 * @param complaint (String) 민원 원문
 * @param feature (String) 기능 설명
 * @param reproduce (List&lt;String&gt;) 재현 순서
 * @param dataSetup (String) 데이터 준비 방법
 * @param target (String) 처리 목표
 * @param checklist (List&lt;String&gt;) 조치 후 확인할 항목
 * @param symptomTest (String) 증상 테스트 실행 명령
 * @param stage (String) 처리 단계
 * @param hints (List&lt;String&gt;) 연 힌트
 * @param hintTotal (int) 전체 힌트 수
 * @param report (Report) 내 장애 보고서
 * @param verification (Verification) 마지막 검증 결과 (없으면 null)
 * @param verifiedAt (OffsetDateTime) 마지막 검증 시각
 * @param answer (Answer) 해설 (검증 통과 전에는 null)
 * @author seulgae
 * @version 1.1, 바탕이 된 개발 과제 연결
 * @see com.seulgae.odyssey.incident.service.DevIncidentService
 */
public record IncidentDetailDTO(Long id, Long todoId, Long sourceTodoId, String sourceTitle, String type,
                                String typeLabel, String difficulty, String difficultyLabel, String title, String branch, String commit, String complaint,
                                String feature, List<String> reproduce, String dataSetup, String target,
                                List<String> checklist, String symptomTest, String stage, List<String> hints,
                                int hintTotal, Report report, Verification verification, OffsetDateTime verifiedAt,
                                Answer answer) {

    /**
     * 개발 과제에서 보는 연결된 장애 과제 한 줄.
     *
     * @param id (Long) 장애 과제 ID
     * @param todoId (Long) 장애 과제의 개발 과제(할 일) ID — 상세로 갈 때 쓴다
     * @param title (String) 티켓 제목
     * @param typeLabel (String) 유형 이름
     * @param difficultyLabel (String) 난이도 이름
     * @param stage (String) 처리 단계
     * @param verdict (String) 마지막 판정 (없으면 null)
     */
    public record Linked(Long id, Long todoId, String title, String typeLabel, String difficultyLabel, String stage,
                         String verdict) {
    }

    /**
     * 내 장애 보고서.
     *
     * @param symptom (String) 현상
     * @param cause (String) 원인
     * @param fix (String) 조치
     * @param measure (String) 전후 수치
     */
    public record Report(String symptom, String cause, String fix, String measure) {
    }

    /**
     * 검증 결과.
     *
     * @param verdict (String) PASS / REWORK
     * @param summary (String) 요약
     * @param checks (List&lt;Check&gt;) 확인 항목
     * @param before (String) 조치 전 수치
     * @param after (String) 조치 후 수치
     * @param review (String) 팀장 리뷰
     * @param nextStudy (String) 이어서 공부할 주제
     */
    public record Verification(String verdict, String summary, List<Check> checks, String before, String after,
                               String review, String nextStudy) {
    }

    /**
     * 검증 확인 항목.
     *
     * @param item (String) 항목
     * @param passed (boolean) 통과했는지
     * @param evidence (String) 근거
     */
    public record Check(String item, boolean passed, String evidence) {
    }

    /**
     * 해설 (검증 통과 후 공개).
     *
     * @param rootCauses (List&lt;RootCause&gt;) 원인
     * @param fixDirection (String) 개선 방향
     * @param acceptance (List&lt;String&gt;) 통과 기준
     * @param learning (String) 배우는 개념
     * @param interviewPoint (String) 면접 포인트
     */
    public record Answer(List<RootCause> rootCauses, String fixDirection, List<String> acceptance, String learning,
                         String interviewPoint) {
    }

    /**
     * 원인 한 곳.
     *
     * @param location (String) 위치
     * @param cause (String) 원인
     * @param howToFind (String) 찾는 방법
     */
    public record RootCause(String location, String cause, String howToFind) {
    }
}
