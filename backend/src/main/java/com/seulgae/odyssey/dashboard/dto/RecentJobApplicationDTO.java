package com.seulgae.odyssey.dashboard.dto;

import java.time.LocalDate;

import com.seulgae.odyssey.job.entity.JobApplicationStatus;

/** 대시보드에서 보여주는 최근 지원 내역 요약. */
public record RecentJobApplicationDTO(
        long id, String companyName, String positionTitle, JobApplicationStatus status, LocalDate appliedDate) {
}
