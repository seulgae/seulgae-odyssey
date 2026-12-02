package com.seulgae.odyssey.incident.controller;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.incident.dto.IncidentCreateRequestDTO;
import com.seulgae.odyssey.incident.dto.IncidentDetailDTO;
import com.seulgae.odyssey.incident.dto.IncidentMiscDTOs.PromptDTO;
import com.seulgae.odyssey.incident.dto.IncidentMiscDTOs.RawTextRequestDTO;
import com.seulgae.odyssey.incident.dto.IncidentMiscDTOs.ReportRequestDTO;
import com.seulgae.odyssey.incident.dto.IncidentMiscDTOs.StageRequestDTO;
import com.seulgae.odyssey.incident.dto.IncidentPromptRequestDTO;
import com.seulgae.odyssey.incident.service.DevIncidentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 장애 과제 (SM 유지보수 실습) API. 모두 로그인이 필요하고, 내 과제만 다룬다.
 *
 * @author seulgae
 * @version 1.1, 바탕이 된 개발 과제로 찾기
 * @see com.seulgae.odyssey.incident.service.DevIncidentService
 */
@RestController
@RequestMapping("/api/v1/dev-incidents")
public class DevIncidentController {

    private final DevIncidentService incidentService;

    public DevIncidentController(DevIncidentService incidentService) {
        this.incidentService = incidentService;
    }

    /**
     * 출제 프롬프트.
     *
     * @param me (LoginMember) 로그인 회원
     * @param request (IncidentPromptRequestDTO) 유형·난이도·추가 요청
     * @return 프롬프트
     */
    @PostMapping("/create-prompt")
    public PromptDTO createPrompt(@AuthenticationPrincipal LoginMember me,
                                  @Valid @RequestBody IncidentPromptRequestDTO request) {
        return incidentService.createPrompt(me.memberId(), request);
    }

    /**
     * 민원 티켓으로 장애 과제 등록 (개발 과제 함께 생성).
     *
     * @param me (LoginMember) 로그인 회원
     * @param request (IncidentCreateRequestDTO) 유형·난이도·AI 답변
     * @return 상세
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IncidentDetailDTO create(@AuthenticationPrincipal LoginMember me,
                                    @Valid @RequestBody IncidentCreateRequestDTO request) {
        return incidentService.create(me.memberId(), request);
    }

    /**
     * 개발 과제에 붙은 장애 과제 상세.
     *
     * @param me (LoginMember) 로그인 회원
     * @param todoId (Long) 개발 과제(할 일) ID
     * @return 상세
     */
    @GetMapping("/by-todo/{todoId}")
    public IncidentDetailDTO byTodo(@AuthenticationPrincipal LoginMember me, @PathVariable Long todoId) {
        return incidentService.byTodo(me.memberId(), todoId);
    }

    /**
     * 한 개발 과제를 바탕으로 만든 장애 과제 목록.
     *
     * @param me (LoginMember) 로그인 회원
     * @param todoId (Long) 바탕이 된 개발 과제 ID
     * @return 연결된 장애 과제
     */
    @GetMapping("/by-source/{todoId}")
    public java.util.List<IncidentDetailDTO.Linked> bySource(@AuthenticationPrincipal LoginMember me,
                                                             @PathVariable Long todoId) {
        return incidentService.bySource(me.memberId(), todoId);
    }

    /**
     * 처리 단계 옮기기.
     *
     * @param me (LoginMember) 로그인 회원
     * @param incidentId (Long) 장애 과제 ID
     * @param request (StageRequestDTO) 단계
     * @return 상세
     */
    @PatchMapping("/{incidentId}/stage")
    public IncidentDetailDTO moveStage(@AuthenticationPrincipal LoginMember me, @PathVariable Long incidentId,
                                       @Valid @RequestBody StageRequestDTO request) {
        return incidentService.moveStage(me.memberId(), incidentId, request.stage());
    }

    /**
     * 장애 보고서 쓰기.
     *
     * @param me (LoginMember) 로그인 회원
     * @param incidentId (Long) 장애 과제 ID
     * @param request (ReportRequestDTO) 현상·원인·조치·전후 수치
     * @return 상세
     */
    @PutMapping("/{incidentId}/report")
    public IncidentDetailDTO writeReport(@AuthenticationPrincipal LoginMember me, @PathVariable Long incidentId,
                                         @Valid @RequestBody ReportRequestDTO request) {
        return incidentService.writeReport(me.memberId(), incidentId, request);
    }

    /**
     * 힌트 하나 더 열기.
     *
     * @param me (LoginMember) 로그인 회원
     * @param incidentId (Long) 장애 과제 ID
     * @return 상세
     */
    @PostMapping("/{incidentId}/hints")
    public IncidentDetailDTO openHint(@AuthenticationPrincipal LoginMember me, @PathVariable Long incidentId) {
        return incidentService.openHint(me.memberId(), incidentId);
    }

    /**
     * 검증 프롬프트.
     *
     * @param me (LoginMember) 로그인 회원
     * @param incidentId (Long) 장애 과제 ID
     * @return 프롬프트
     */
    @GetMapping("/{incidentId}/verify-prompt")
    public PromptDTO verifyPrompt(@AuthenticationPrincipal LoginMember me, @PathVariable Long incidentId) {
        return incidentService.verifyPrompt(me.memberId(), incidentId);
    }

    /**
     * 검증 결과 저장 (통과면 완료).
     *
     * @param me (LoginMember) 로그인 회원
     * @param incidentId (Long) 장애 과제 ID
     * @param request (RawTextRequestDTO) AI 답변 원문
     * @return 상세
     */
    @PostMapping("/{incidentId}/verification")
    public IncidentDetailDTO applyVerification(@AuthenticationPrincipal LoginMember me, @PathVariable Long incidentId,
                                               @Valid @RequestBody RawTextRequestDTO request) {
        return incidentService.applyVerification(me.memberId(), incidentId, request.rawText());
    }
}
