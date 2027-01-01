package com.seulgae.odyssey.research.study.dto.response;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 문제 응답이다. 출처 글 정보와 복습 상태를 함께 담는다.
 *
 * @param id 문제 식별자
 * @param postSlug 출처 글 주소
 * @param postTitle 출처 글 제목
 * @param postStatus 출처 글 정리 상태
 * @param postCategoryId 출처 글 카테고리 식별자(없으면 null)
 * @param type 유형
 * @param difficulty 난이도
 * @param question 문제
 * @param choices 객관식 보기
 * @param answerIndex 객관식 정답 번호(0부터)
 * @param choiceExplanations 객관식 보기별 해설
 * @param acceptedAnswers 단답형 인정 답
 * @param modelAnswer 서술형 모범 답안
 * @param rubric 서술형 채점 기준
 * @param explanation 해설
 * @param sourceQuote 근거 문장
 * @param sourceBlockIndex 근거 본문 블록 번호
 * @param hidden 숨김
 * @param stale 문제를 확인한 뒤 글 제목·본문이 바뀌었으면 true
 * @param reviewStage 복습 단계
 * @param nextReviewOn 다음 복습일
 * @param inWrongNote 오답 노트에 있음
 * @param correctStreak 연속 정답 수
 * @param lastResult 마지막 결과
 * @param lastAttemptedAt 마지막으로 푼 시각
 * @param createdAt 만든 시각
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see com.seulgae.odyssey.research.study.service.QuestionResponseAssembler
 */
public record QuestionResponseDTO(Long id, String postSlug, String postTitle, String postStatus, String postCategoryId,
                                  String type, String difficulty, String question, List<String> choices,
                                  Integer answerIndex, List<String> choiceExplanations, List<String> acceptedAnswers,
                                  String modelAnswer, List<String> rubric, String explanation, String sourceQuote,
                                  Integer sourceBlockIndex, boolean hidden, boolean stale, int reviewStage,
                                  LocalDate nextReviewOn, boolean inWrongNote, int correctStreak, String lastResult,
                                  OffsetDateTime lastAttemptedAt, OffsetDateTime createdAt) {
}
