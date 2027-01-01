package com.seulgae.odyssey.research.study.dto.response;

/**
 * 오답 노트 한 문제이다.
 *
 * @param question 문제
 * @param lastAnswer 마지막으로 낸 답(기록이 없으면 null)
 * @param wrongCount 틀림·일부 맞음 기록 수
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see QuestionResponseDTO
 */
public record WrongNoteItemResponseDTO(QuestionResponseDTO question, String lastAnswer, long wrongCount) {
}
