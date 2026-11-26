package com.seulgae.odyssey.job.controller;

import java.util.List;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.job.dto.JobApplicationRequestDTO;
import com.seulgae.odyssey.job.dto.JobApplicationStatusRequestDTO;
import com.seulgae.odyssey.job.dto.JobApplicationViewDTO;
import com.seulgae.odyssey.job.service.JobApplicationService;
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
 * 회사 지원 현황 API. 로그인 회원의 지원 내역만 다룬다.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.job.service.JobApplicationService
 */
@RestController
@RequestMapping("/api/v1/job-applications")
public class JobApplicationController {

    private final JobApplicationService jobApplicationService;

    public JobApplicationController(JobApplicationService jobApplicationService) {
        this.jobApplicationService = jobApplicationService;
    }

    /**
     * GET /api/v1/job-applications — 지원 현황 목록 (최근 수정 순).
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @return 지원 현황 목록
     */
    @GetMapping
    public List<JobApplicationViewDTO> list(@AuthenticationPrincipal LoginMember me) {
        return jobApplicationService.findAll(me.memberId());
    }

    /**
     * POST /api/v1/job-applications — 지원 내역을 추가한다.
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @param request (JobApplicationRequestDTO) 지원 내용
     * @return 201 + 추가된 지원 내역
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JobApplicationViewDTO create(@AuthenticationPrincipal LoginMember me,
                                        @Valid @RequestBody JobApplicationRequestDTO request) {
        return jobApplicationService.create(me.memberId(), request);
    }

    /**
     * PUT /api/v1/job-applications/{jobApplicationId} — 지원 내역을 수정한다.
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @param jobApplicationId (Long) 지원 내역 ID
     * @param request (JobApplicationRequestDTO) 수정 내용
     * @return 수정된 지원 내역
     */
    @PutMapping("/{jobApplicationId}")
    public JobApplicationViewDTO update(@AuthenticationPrincipal LoginMember me,
                                        @PathVariable Long jobApplicationId,
                                        @Valid @RequestBody JobApplicationRequestDTO request) {
        return jobApplicationService.update(me.memberId(), jobApplicationId, request);
    }

    /**
     * PATCH /api/v1/job-applications/{jobApplicationId}/status — 진행 단계만 바꾼다.
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @param jobApplicationId (Long) 지원 내역 ID
     * @param request (JobApplicationStatusRequestDTO) 새 단계
     * @return 변경된 지원 내역
     */
    @PatchMapping("/{jobApplicationId}/status")
    public JobApplicationViewDTO changeStatus(@AuthenticationPrincipal LoginMember me,
                                              @PathVariable Long jobApplicationId,
                                              @Valid @RequestBody JobApplicationStatusRequestDTO request) {
        return jobApplicationService.changeStatus(me.memberId(), jobApplicationId, request.status());
    }

    /**
     * DELETE /api/v1/job-applications/{jobApplicationId} — 지원 내역을 삭제한다.
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @param jobApplicationId (Long) 지원 내역 ID
     */
    @DeleteMapping("/{jobApplicationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal LoginMember me, @PathVariable Long jobApplicationId) {
        jobApplicationService.delete(me.memberId(), jobApplicationId);
    }
}
