package com.seulgae.odyssey.job.service;

import java.util.List;

import com.seulgae.odyssey.job.dto.JobApplicationRequestDTO;
import com.seulgae.odyssey.job.dto.JobApplicationViewDTO;
import com.seulgae.odyssey.job.entity.JobApplicationStatus;

/** 모든 메서드는 memberId 범위 안에서만 동작한다. 남의 항목이면 NotFoundException */
public interface JobApplicationService {

    List<JobApplicationViewDTO> findAll(Long memberId);

    JobApplicationViewDTO create(Long memberId, JobApplicationRequestDTO request);

    JobApplicationViewDTO update(Long memberId, Long jobApplicationId, JobApplicationRequestDTO request);

    JobApplicationViewDTO changeStatus(Long memberId, Long jobApplicationId, JobApplicationStatus status);

    void delete(Long memberId, Long jobApplicationId);
}
