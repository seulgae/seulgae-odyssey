package com.seulgae.odyssey.job.service.impl;

import java.util.List;

import com.seulgae.odyssey.global.error.NotFoundException;
import com.seulgae.odyssey.job.dto.JobApplicationRequestDTO;
import com.seulgae.odyssey.job.dto.JobApplicationViewDTO;
import com.seulgae.odyssey.job.entity.JobApplication;
import com.seulgae.odyssey.job.entity.JobApplicationStatus;
import com.seulgae.odyssey.job.repository.JobApplicationRepository;
import com.seulgae.odyssey.job.service.JobApplicationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 회사 지원 현황 서비스 구현.
 *
 * @author seulgae
 * @version 1.0, Phase 02 로그인·할 일·학습·지원 현황
 * @see com.seulgae.odyssey.job.service.JobApplicationService
 */
@Service
@Transactional(readOnly = true)
public class JobApplicationServiceImpl implements JobApplicationService {

    private final JobApplicationRepository jobApplicationRepository;

    public JobApplicationServiceImpl(JobApplicationRepository jobApplicationRepository) {
        this.jobApplicationRepository = jobApplicationRepository;
    }

    @Override
    public List<JobApplicationViewDTO> findAll(Long memberId) {
        return jobApplicationRepository.findByMemberIdOrderByUpdatedAtDescIdDesc(memberId).stream()
                .map(JobApplicationViewDTO::from).toList();
    }

    @Override
    @Transactional
    public JobApplicationViewDTO create(Long memberId, JobApplicationRequestDTO r) {
        JobApplication job = new JobApplication(memberId, r.companyName().strip(), r.positionTitle(), r.status(),
                r.channel(), emptyToNull(r.postingUrl()), r.appliedDate(), r.deadlineDate(), r.memo());
        return JobApplicationViewDTO.from(jobApplicationRepository.save(job));
    }

    @Override
    @Transactional
    public JobApplicationViewDTO update(Long memberId, Long jobApplicationId, JobApplicationRequestDTO r) {
        JobApplication job = get(memberId, jobApplicationId);
        job.update(r.companyName().strip(), r.positionTitle(), r.status(), r.channel(),
                emptyToNull(r.postingUrl()), r.appliedDate(), r.deadlineDate(), r.memo());
        return JobApplicationViewDTO.from(job);
    }

    @Override
    @Transactional
    public JobApplicationViewDTO changeStatus(Long memberId, Long jobApplicationId, JobApplicationStatus status) {
        JobApplication job = get(memberId, jobApplicationId);
        job.changeStatus(status);
        return JobApplicationViewDTO.from(job);
    }

    @Override
    @Transactional
    public void delete(Long memberId, Long jobApplicationId) {
        jobApplicationRepository.delete(get(memberId, jobApplicationId));
    }

    private JobApplication get(Long memberId, Long jobApplicationId) {
        return jobApplicationRepository.findByIdAndMemberId(jobApplicationId, memberId)
                .orElseThrow(() -> new NotFoundException("지원 내역을 찾을 수 없습니다."));
    }

    private static String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
