package com.seulgae.odyssey.job.dto;

import java.time.LocalDate;

import com.seulgae.odyssey.job.entity.JobApplication;
import com.seulgae.odyssey.job.entity.JobApplicationStatus;

/**
 * 지원 현황 응답.
 *
 * @author seulgae
 * @version 1.1, 연결된 채용 공고 ID 추가
 * @see com.seulgae.odyssey.job.entity.JobApplication
 */
public record JobApplicationViewDTO(Long id, String companyName, String positionTitle,
                                    JobApplicationStatus status, String channel, String postingUrl,
                                    LocalDate appliedDate, LocalDate deadlineDate, String memo,
                                    Long jobPostingId) {

    /**
     * 엔티티를 응답 형식으로 바꾼다.
     *
     * @param job (JobApplication) 지원 현황 엔티티
     * @return 지원 현황 응답
     */
    public static JobApplicationViewDTO from(JobApplication job) {
        return new JobApplicationViewDTO(job.getId(), job.getCompanyName(), job.getPositionTitle(),
                job.getStatus(), job.getChannel(), job.getPostingUrl(), job.getAppliedDate(),
                job.getDeadlineDate(), job.getMemo(), job.getJobPostingId());
    }
}
