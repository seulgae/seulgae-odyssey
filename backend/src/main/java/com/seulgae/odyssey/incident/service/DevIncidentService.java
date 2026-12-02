package com.seulgae.odyssey.incident.service;

import com.seulgae.odyssey.incident.dto.IncidentCreateRequestDTO;
import com.seulgae.odyssey.incident.dto.IncidentDetailDTO;
import com.seulgae.odyssey.incident.dto.IncidentMiscDTOs.PromptDTO;
import com.seulgae.odyssey.incident.dto.IncidentMiscDTOs.ReportRequestDTO;
import com.seulgae.odyssey.incident.dto.IncidentPromptRequestDTO;
import com.seulgae.odyssey.incident.entity.IncidentStage;

/**
 * 장애 과제 (SM 유지보수 실습).
 * <ol>
 *   <li>출제 프롬프트 → 실습 저장소의 코딩 AI 가 장애를 심고 민원 티켓(JSON) → 등록 (개발 과제로 함께 생성)</li>
 *   <li>재현 → 원인 분석 → 조치 단계를 옮기며 장애 보고서를 쓰고, 막히면 힌트를 하나씩 연다</li>
 *   <li>검증 프롬프트 → 코딩 AI 가 조치를 검증(JSON) → 통과하면 완료되고 해설이 열린다</li>
 * </ol>
 *
 * @author seulgae
 * @version 1.1, 과제 정의서 바탕 출제·연결
 * @see com.seulgae.odyssey.incident.service.impl.DevIncidentServiceImpl
 */
public interface DevIncidentService {

    /**
     * 출제 프롬프트를 만든다. 이미 낸 과제 제목을 넣어 주제가 겹치지 않게 한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param request (IncidentPromptRequestDTO) 유형·난이도·추가 요청
     * @return 프롬프트
     */
    PromptDTO createPrompt(Long memberId, IncidentPromptRequestDTO request);

    /**
     * 민원 티켓으로 장애 과제를 등록한다. 개발 과제(할 일)도 함께 만든다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param request (IncidentCreateRequestDTO) 유형·난이도·AI 답변
     * @return 상세
     * @exception com.seulgae.odyssey.global.error.InvalidRequestException 형식이 틀렸거나 정답 봉인을 풀 수 없을 때
     */
    IncidentDetailDTO create(Long memberId, IncidentCreateRequestDTO request);

    /**
     * 개발 과제에 붙은 장애 과제 상세.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param todoId (Long) 개발 과제(할 일) ID
     * @return 상세
     * @exception com.seulgae.odyssey.global.error.NotFoundException 장애 과제가 아니거나 남의 것일 때
     */
    IncidentDetailDTO byTodo(Long memberId, Long todoId);

    /**
     * 한 개발 과제를 바탕으로 만든 장애 과제 목록.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param sourceTodoId (Long) 바탕이 된 개발 과제 ID
     * @return 연결된 장애 과제 (최근 순)
     */
    java.util.List<IncidentDetailDTO.Linked> bySource(Long memberId, Long sourceTodoId);

    /**
     * 처리 단계를 옮긴다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param incidentId (Long) 장애 과제 ID
     * @param stage (IncidentStage) 옮길 단계
     * @return 상세
     * @exception com.seulgae.odyssey.global.error.InvalidRequestException 완료로 옮기려 하거나 이미 완료됐을 때
     */
    IncidentDetailDTO moveStage(Long memberId, Long incidentId, IncidentStage stage);

    /**
     * 장애 보고서를 고쳐 쓴다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param incidentId (Long) 장애 과제 ID
     * @param report (ReportRequestDTO) 현상·원인·조치·전후 수치
     * @return 상세
     */
    IncidentDetailDTO writeReport(Long memberId, Long incidentId, ReportRequestDTO report);

    /**
     * 힌트를 하나 더 연다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param incidentId (Long) 장애 과제 ID
     * @return 상세
     * @exception com.seulgae.odyssey.global.error.ConflictException 힌트를 모두 열었을 때
     */
    IncidentDetailDTO openHint(Long memberId, Long incidentId);

    /**
     * 검증 프롬프트를 만든다. 정답은 Base64 로 봉인한 채 넣는다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param incidentId (Long) 장애 과제 ID
     * @return 프롬프트
     */
    PromptDTO verifyPrompt(Long memberId, Long incidentId);

    /**
     * 검증 결과를 저장한다. 통과면 장애 과제와 개발 과제를 완료한다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param incidentId (Long) 장애 과제 ID
     * @param rawText (String) AI 답변 원문
     * @return 상세
     * @exception com.seulgae.odyssey.global.error.InvalidRequestException 형식이 틀렸을 때
     */
    IncidentDetailDTO applyVerification(Long memberId, Long incidentId, String rawText);
}
