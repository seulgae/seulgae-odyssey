package com.seulgae.odyssey.research.study.dto.request;

/**
 * 문제의 표시 상태만 바꾸는 요청이다. 보낸 칸만 바꾼다.
 *
 * @param hidden 숨기면 true, 다시 보이게 하면 false
 * @param inWrongNote 오답 노트에서 빼려면 false(true 는 받지 않음)
 * @param checked 글이 바뀐 뒤에도 맞다고 확인하면 true(false 는 받지 않음)
 * @author 길태형
 * @version 1.0, 학습실 추가
 * @see "None"
 */
public record QuestionPatchRequestDTO(Boolean hidden, Boolean inWrongNote, Boolean checked) {
}
