package com.seulgae.odyssey.dashboard.dto;

import com.seulgae.odyssey.job.entity.JobApplicationStatus;

/** 로그인 회원의 지원 단계별 건수. */
public record JobStatusCountDTO(JobApplicationStatus status, long count) {
}
