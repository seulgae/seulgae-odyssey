package com.seulgae.odyssey.job.service.impl;

import java.util.List;
import java.util.TreeMap;

import com.seulgae.odyssey.global.error.NotFoundException;
import com.seulgae.odyssey.job.dto.JobApplicationRequestDTO;
import com.seulgae.odyssey.job.dto.JobApplicationViewDTO;
import com.seulgae.odyssey.job.dto.JobPostingUpdatesDTO;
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

    private static final String AI_MEMO_START = "----- AI 공고 정리 -----\n";
    private static final String AI_MEMO_END = "\n----- AI 공고 정리 끝 -----";
    private static final int MEMO_LIMIT = 2000;

    private final JobApplicationRepository jobApplicationRepository;

    public JobApplicationServiceImpl(JobApplicationRepository jobApplicationRepository) {
        this.jobApplicationRepository = jobApplicationRepository;
    }

    @Override
    public List<JobApplicationViewDTO> findAll(Long memberId) {
        return jobApplicationRepository.findByMemberIdOrderByAppliedDate(memberId).stream()
                .map(JobApplicationViewDTO::from).toList();
    }

    @Override
    @Transactional
    public JobApplicationViewDTO create(Long memberId, JobApplicationRequestDTO r) {
        JobApplication job = new JobApplication(memberId, r.companyName().strip(), r.positionTitle(), r.status(),
                r.channel(), emptyToNull(r.postingUrl()), r.appliedDate(), r.deadlineDate(), r.memo());
        updateResumeView(job, r);
        return JobApplicationViewDTO.from(jobApplicationRepository.save(job));
    }

    @Override
    @Transactional
    public JobApplicationViewDTO update(Long memberId, Long jobApplicationId, JobApplicationRequestDTO r) {
        JobApplication job = get(memberId, jobApplicationId);
        updateResumeView(job, r);
        job.update(r.companyName().strip(), r.positionTitle(), r.status(), r.channel(),
                emptyToNull(r.postingUrl()), r.appliedDate(), r.deadlineDate(), r.memo());
        return JobApplicationViewDTO.from(job);
    }

    private static void updateResumeView(JobApplication job, JobApplicationRequestDTO request) {
        if (request.resumeViewed() == null) return;
        if (request.resumeViewed() && request.resumeViewedDate() == null) {
            throw new IllegalArgumentException("이력서 열람일을 선택해 주세요.");
        }
        job.updateResumeViewedDate(request.resumeViewed() ? request.resumeViewedDate() : null);
    }

    @Override
    @Transactional
    public void updatePostings(Long memberId, List<JobPostingUpdatesDTO.Update> updates) {
        var ordered = new TreeMap<Long, JobPostingUpdatesDTO.Update>();
        for (var update : updates) {
            if (ordered.putIfAbsent(update.id(), update) != null) {
                throw new IllegalArgumentException("같은 지원 내역을 두 번 수정할 수 없습니다.");
            }
        }
        // 동일한 순서로 잠가 서로 겹치는 일괄 수정 요청 간 교착을 피한다.
        var jobs = ordered.keySet().stream().map(id -> get(memberId, id)).toList();
        for (var job : jobs) {
            var update = ordered.get(job.getId());
            String position = emptyToNull(update.positionTitle());
            String channel = emptyToNull(update.channel());
            String memo = emptyToNull(update.memo());
            if (position == null && channel == null && update.deadlineDate() == null && memo == null) {
                throw new IllegalArgumentException(job.getCompanyName() + "의 수정할 공고 정보가 비어 있어요.");
            }
            job.updatePostingDetails(position, channel, update.deadlineDate(),
                    memo == null ? null : mergePostingMemo(job, memo));
        }
    }

    private static String mergePostingMemo(JobApplication job, String memo) {
        if (memo.contains(AI_MEMO_START.strip()) || memo.contains(AI_MEMO_END.strip())) {
            throw new IllegalArgumentException(job.getCompanyName() + "의 AI 답변에는 공고 정리 구분선을 넣을 수 없어요.");
        }
        String section = AI_MEMO_START + memo + AI_MEMO_END;
        String existing = job.getMemo() == null ? "" : job.getMemo();
        int start = existing.indexOf(AI_MEMO_START);
        int end = start < 0 ? -1 : existing.indexOf(AI_MEMO_END, start + AI_MEMO_START.length());
        String merged = end >= 0
                ? existing.substring(0, start) + section + existing.substring(end + AI_MEMO_END.length())
                : existing.isBlank() ? section : existing + "\n\n" + section;
        if (merged.length() > MEMO_LIMIT) {
            throw new IllegalArgumentException(job.getCompanyName() + "의 기존 메모와 AI 메모를 합하면 2,000자를 넘어요.");
        }
        return merged;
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
