package com.seulgae.odyssey.research.study.dto.response;

/**
 * 학습실 홈의 글별 문제 묶음 한 줄이다.
 *
 * @param slug 글 주소
 * @param title 글 제목
 * @param status 글 정리 상태
 * @param categoryId 카테고리 식별자
 * @param count 문제 수(숨김 제외)
 * @param accuracy 이 묶음의 전체 정답률(기록이 없으면 null)
 * @param due 오늘까지 복습할 문제 수
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see StudySummaryResponseDTO
 */
public record StudySetResponseDTO(String slug, String title, String status, String categoryId, long count,
                                  Double accuracy, long due) {
}
