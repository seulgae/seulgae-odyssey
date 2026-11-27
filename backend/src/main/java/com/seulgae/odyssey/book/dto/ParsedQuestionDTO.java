package com.seulgae.odyssey.book.dto;

import java.util.List;

import com.seulgae.odyssey.book.entity.QuestionType;

/**
 * md에서 읽은 문제 하나.
 *
 * @param type (QuestionType) 객관식 / 서술형
 * @param question (String) 질문
 * @param options (List&lt;String&gt;) 객관식 보기 (서술형이면 빈 목록)
 * @param answerNo (Integer) 객관식 정답 번호 (1부터, 서술형이면 null)
 * @param modelAnswer (String) 서술형 모범답안 (객관식이면 null)
 * @param criteria (List&lt;String&gt;) 서술형 채점 기준 (없으면 빈 목록)
 * @param explanation (String) 해설 (없으면 null)
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.service.impl.BookMarkdownParser
 */
public record ParsedQuestionDTO(QuestionType type, String question, List<String> options, Integer answerNo,
                                String modelAnswer, List<String> criteria, String explanation) {
}
