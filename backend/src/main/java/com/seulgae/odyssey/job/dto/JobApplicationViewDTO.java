package com.seulgae.odyssey.job.dto;

import java.time.LocalDate;

import com.seulgae.odyssey.job.entity.JobApplication;
import com.seulgae.odyssey.job.entity.JobApplicationStatus;

/** 지원 현황 응답 */
public record JobApplicationViewDTO(Long id, String companyName, String positionTitle,
                                    JobApplicationStatus status, String channel, String postingUrl,
                                    LocalDate appliedDate, LocalDate deadlineDate, String memo) {

    public static JobApplicationViewDTO from(JobApplication job) {
        return new JobApplicationViewDTO(job.getId(), job.getCompanyName(), job.getPositionTitle(),
                job.getStatus(), job.getChannel(), job.getPostingUrl(), job.getAppliedDate(),
                job.getDeadlineDate(), job.getMemo());
    }
}
