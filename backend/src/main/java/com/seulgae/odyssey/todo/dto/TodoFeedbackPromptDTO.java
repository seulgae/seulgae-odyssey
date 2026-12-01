package com.seulgae.odyssey.todo.dto;

/**
 * 하루 회고용 AI 피드백 프롬프트.
 *
 * @param prompt (String) AI 에 붙여넣을 프롬프트 (돌아볼 할 일이 없으면 빈 문자열)
 * @param completedCount (int) 그날 완료한 할 일 수
 * @param heldCount (int) 보류 중인 할 일 수
 * @author seulgae
 * @version 1.0, 보류·완료 내용·AI 피드백
 * @see com.seulgae.odyssey.todo.service.TodoFeedbackService
 */
public record TodoFeedbackPromptDTO(String prompt, int completedCount, int heldCount) {
}
