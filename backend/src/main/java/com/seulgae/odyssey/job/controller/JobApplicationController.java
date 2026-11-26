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

@RestController
@RequestMapping("/api/v1/job-applications")
public class JobApplicationController {

    private final JobApplicationService jobApplicationService;

    public JobApplicationController(JobApplicationService jobApplicationService) {
        this.jobApplicationService = jobApplicationService;
    }

    @GetMapping
    public List<JobApplicationViewDTO> list(@AuthenticationPrincipal LoginMember me) {
        return jobApplicationService.findAll(me.memberId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JobApplicationViewDTO create(@AuthenticationPrincipal LoginMember me,
                                        @Valid @RequestBody JobApplicationRequestDTO request) {
        return jobApplicationService.create(me.memberId(), request);
    }

    @PutMapping("/{jobApplicationId}")
    public JobApplicationViewDTO update(@AuthenticationPrincipal LoginMember me,
                                        @PathVariable Long jobApplicationId,
                                        @Valid @RequestBody JobApplicationRequestDTO request) {
        return jobApplicationService.update(me.memberId(), jobApplicationId, request);
    }

    @PatchMapping("/{jobApplicationId}/status")
    public JobApplicationViewDTO changeStatus(@AuthenticationPrincipal LoginMember me,
                                              @PathVariable Long jobApplicationId,
                                              @Valid @RequestBody JobApplicationStatusRequestDTO request) {
        return jobApplicationService.changeStatus(me.memberId(), jobApplicationId, request.status());
    }

    @DeleteMapping("/{jobApplicationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal LoginMember me, @PathVariable Long jobApplicationId) {
        jobApplicationService.delete(me.memberId(), jobApplicationId);
    }
}
