package com.seulgae.odyssey.research.study.dto.response;

import java.util.List;

/**
 * 학습실 홈 요약이다.
 *
 * @param due 오늘까지 복습할 문제 수
 * @param wrong 오답 노트 문제 수
 * @param fresh 아직 안 푼 문제 수
 * @param stale 글이 바뀌어 확인이 필요한 문제 수
 * @param weekCount 이번 주(월요일부터) 푼 횟수
 * @param weekAccuracy 이번 주 정답률(기록이 없으면 null)
 * @param streakDays 연속 학습일(카테고리 무관)
 * @param sets 글별 문제 묶음
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see StudySetResponseDTO
 */
public record StudySummaryResponseDTO(long due, long wrong, long fresh, long stale, long weekCount,
                                      Double weekAccuracy, int streakDays, List<StudySetResponseDTO> sets) {
}
