package com.seulgae.odyssey.dashboard.dto;

/** 학습 집계. averageProgress 는 전체 항목 진행률 평균(0~100) */
public record StudySummaryDTO(Long totalCount, Long inProgressCount, Long completedCount, Integer averageProgress) {
}
