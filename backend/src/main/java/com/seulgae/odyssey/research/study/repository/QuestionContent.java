package com.seulgae.odyssey.research.study.repository;

import java.util.List;

/**
 * 문제의 내용 칸 묶음이다(복습 상태 제외). 저장·수정 때 검사를 마친 값만 담는다.
 *
 * @param type 유형(choice, short, essay)
 * @param difficulty 난이도(basic, interview, advanced)
 * @param question 문제
 * @param choices 객관식 보기(다른 유형은 null)
 * @param answerIndex 객관식 정답 번호 0부터(다른 유형은 null)
 * @param choiceExplanations 객관식 보기별 해설(없으면 null)
 * @param acceptedAnswers 단답형 인정 답(다른 유형은 null)
 * @param modelAnswer 서술형 모범 답안(다른 유형은 null)
 * @param rubric 서술형 채점 기준(다른 유형은 null)
 * @param explanation 해설
 * @param sourceQuote 근거 문장(없으면 null)
 * @param sourceBlockIndex 근거 본문 블록 번호(없으면 null)
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see Question
 */
public record QuestionContent(String type, String difficulty, String question, List<String> choices,
                              Integer answerIndex, List<String> choiceExplanations, List<String> acceptedAnswers,
                              String modelAnswer, List<String> rubric, String explanation, String sourceQuote,
                              Integer sourceBlockIndex) {
}
