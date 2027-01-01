package com.seulgae.odyssey.research.study.dto.request;

import java.util.List;

/**
 * 문제 하나 저장·수정 요청이다. 유형별 필수 값은 QuestionValidator 가 검사하고, 다른 유형의 칸은 저장할 때 버린다.
 *
 * @param type 유형(choice, short, essay)
 * @param difficulty 난이도(basic, interview, advanced)
 * @param question 문제
 * @param choices 객관식 보기(2~6개)
 * @param answerIndex 객관식 정답 번호(0부터)
 * @param choiceExplanations 객관식 보기별 해설(없거나 보기 수와 같음)
 * @param acceptedAnswers 단답형 인정 답(1개 이상)
 * @param modelAnswer 서술형 모범 답안
 * @param rubric 서술형 채점 기준(1개 이상)
 * @param explanation 해설
 * @param sourceQuote 근거 문장
 * @param sourceBlockIndex 근거 본문 블록 번호
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see com.seulgae.odyssey.research.study.service.QuestionValidator
 */
public record QuestionRequestDTO(String type, String difficulty, String question, List<String> choices,
                                 Integer answerIndex, List<String> choiceExplanations, List<String> acceptedAnswers,
                                 String modelAnswer, List<String> rubric, String explanation, String sourceQuote,
                                 Integer sourceBlockIndex) {
}
