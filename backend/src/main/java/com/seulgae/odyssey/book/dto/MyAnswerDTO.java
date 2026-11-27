package com.seulgae.odyssey.book.dto;

import com.seulgae.odyssey.book.entity.BookAnswer;

/**
 * 내 답안과 채점 결과.
 *
 * @param choiceNo (Integer) 객관식에서 고른 번호
 * @param text (String) 서술형 답안
 * @param correct (Boolean) 정답 여부 (서술형은 채점 전 null)
 * @param score (Integer) 서술형 점수 (채점 전 null)
 * @param feedback (String) 서술형 피드백
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.dto.QuestionViewDTO
 */
public record MyAnswerDTO(Integer choiceNo, String text, Boolean correct, Integer score, String feedback) {

    /**
     * 엔티티를 응답으로 바꾼다.
     *
     * @param answer (BookAnswer) 답안 (null 가능)
     * @return 답안 응답 (답안이 없으면 null)
     */
    public static MyAnswerDTO from(BookAnswer answer) {
        if (answer == null) {
            return null;
        }
        return new MyAnswerDTO(answer.getChoiceNo(), answer.getAnswerText(), answer.getCorrect(),
                answer.getScore(), answer.getFeedback());
    }
}
