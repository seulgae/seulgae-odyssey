package com.seulgae.odyssey.study.controller;

import java.util.List;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.study.dto.StudyBulkDeleteRequestDTO;
import com.seulgae.odyssey.study.dto.StudyBulkDeleteResultDTO;
import com.seulgae.odyssey.study.dto.StudyProgressRequestDTO;
import com.seulgae.odyssey.study.dto.StudyViewDTO;
import com.seulgae.odyssey.study.dto.StudyRequestDTO;
import com.seulgae.odyssey.study.service.StudyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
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
 * 학습 진도 API. 로그인 회원의 학습 항목만 다룬다.
 *
 * @author seulgae
 * @version 1.1, 선택 삭제·구독 취소
 * @see com.seulgae.odyssey.study.service.StudyService
 */
@RestController
@RequestMapping("/api/v1/studies")
public class StudyController {

    private final StudyService studyService;

    public StudyController(StudyService studyService) {
        this.studyService = studyService;
    }

    /**
     * GET /api/v1/studies — 학습 목록 (최근 수정 순).
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @return 학습 목록
     */
    @GetMapping
    public List<StudyViewDTO> list(@AuthenticationPrincipal LoginMember me) {
        return studyService.findAll(me.memberId());
    }

    /**
     * POST /api/v1/studies — 학습 항목을 추가한다.
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @param request (StudyRequestDTO) 학습 내용
     * @return 201 + 추가된 학습
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudyViewDTO create(@AuthenticationPrincipal LoginMember me, @Valid @RequestBody StudyRequestDTO request) {
        return studyService.create(me.memberId(), request);
    }

    /**
     * PUT /api/v1/studies/{studyId} — 학습 항목을 수정한다.
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @param studyId (Long) 학습 ID
     * @param request (StudyRequestDTO) 수정 내용
     * @return 수정된 학습
     */
    @PutMapping("/{studyId}")
    public StudyViewDTO update(@AuthenticationPrincipal LoginMember me, @PathVariable Long studyId,
                           @Valid @RequestBody StudyRequestDTO request) {
        return studyService.update(me.memberId(), studyId, request);
    }

    /**
     * PATCH /api/v1/studies/{studyId}/progress — 진도만 바꾼다. (모바일 +1 / -1 버튼)
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @param studyId (Long) 학습 ID
     * @param request (StudyProgressRequestDTO) 새 진도 (누적값)
     * @return 변경된 학습
     */
    @PatchMapping("/{studyId}/progress")
    public StudyViewDTO changeProgress(@AuthenticationPrincipal LoginMember me, @PathVariable Long studyId,
                                   @Valid @RequestBody StudyProgressRequestDTO request) {
        return studyService.changeProgress(me.memberId(), studyId, request.currentAmount());
    }

    /**
     * POST /api/v1/studies/bulk-delete — 고른 학습을 한 번에 지운다. 문제집 항목은 구독 취소(답안·메모·오답 노트 삭제)한다.
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @param request (StudyBulkDeleteRequestDTO) 지울 학습 ID
     * @return 지운 수와 구독 취소 수
     */
    @PostMapping("/bulk-delete")
    public StudyBulkDeleteResultDTO deleteSelected(
            @AuthenticationPrincipal LoginMember me,
            @Valid @RequestBody StudyBulkDeleteRequestDTO request) {
        return studyService.deleteSelected(me.memberId(), request.ids());
    }

    /**
     * DELETE /api/v1/studies/{studyId} — 학습 항목을 삭제한다.
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @param studyId (Long) 학습 ID
     */
    @DeleteMapping("/{studyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal LoginMember me, @PathVariable Long studyId) {
        studyService.delete(me.memberId(), studyId);
    }
}
