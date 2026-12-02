package com.seulgae.odyssey.incident.entity;

import java.util.List;

/**
 * AI 답변에서 읽어 검사를 마친 민원 티켓과 봉인을 푼 정답. (저장 전)
 *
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
 * @param answerJson (String) 봉인을 푼 정답 JSON
 * @author seulgae
 * @version 1.0, 장애 과제 (SM 유지보수 실습)
 * @see DevIncident
 */
public record IncidentTicket(String title, String branch, String commit, String complaint, String feature,
                             List<String> reproduce, String dataSetup, String target, List<String> checklist,
                             String symptomTest, String answerJson) {
}
