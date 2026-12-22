package com.seulgae.odyssey.job.controller;

import java.util.List;

import com.seulgae.odyssey.global.security.LoginMember;
import com.seulgae.odyssey.job.dto.JobApplicationRequestDTO;
import com.seulgae.odyssey.job.dto.JobApplicationStatusRequestDTO;
import com.seulgae.odyssey.job.dto.JobApplicationViewDTO;
import com.seulgae.odyssey.job.dto.JobPostingUpdatesDTO;
import com.seulgae.odyssey.job.service.JobApplicationService;
import com.seulgae.odyssey.job.service.JobPostingMemoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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
    private final JobPostingMemoService jobPostingMemoService;

    public JobApplicationController(JobApplicationService jobApplicationService, JobPostingMemoService jobPostingMemoService) {
        this.jobApplicationService = jobApplicationService;
        this.jobPostingMemoService = jobPostingMemoService;
    }

    /**
     * GET /api/v1/job-applications — 지원 현황 목록 (최근 지원일 순).
     *
     * @param me (LoginMember) 로그인 회원 (세션)
     * @return 지원 현황 목록
     */
    @GetMapping
    public List<JobApplicationViewDTO> list(@AuthenticationPrincipal LoginMember me) {
        return jobApplicationService.findAll(me.memberId());
    }

    /** 공개 공고에서 메모 초안을 생성한다. 지원 내역은 저장하지 않는다. */
    @PostMapping("/posting-memo")
    public PostingMemo previewPosting(@Valid @RequestBody PostingMemoRequest request) {
        return new PostingMemo(jobPostingMemoService.readMemo(request.postingUrl()));
    }

    /** 메모를 가져올 공고의 주소. */
    public record PostingMemoRequest(
            @NotBlank(message = "공고 주소를 입력해 주세요.")
            @Size(max = 500, message = "공고 주소는 500자 이하입니다.")
            String postingUrl) {
    }

    /** 공고에서 추출한 메모 초안. */
    public record PostingMemo(String memo) {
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

    /** 선택한 지원 내역의 공고 정보를 한 번에 반영한다. */
    @PostMapping("/bulk-posting-update")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updatePostings(@AuthenticationPrincipal LoginMember me,
                               @Valid @RequestBody JobPostingUpdatesDTO request) {
        jobApplicationService.updatePostings(me.memberId(), request.updates());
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
