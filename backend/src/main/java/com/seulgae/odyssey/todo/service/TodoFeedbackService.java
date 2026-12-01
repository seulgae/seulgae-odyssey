package com.seulgae.odyssey.todo.service;

import com.seulgae.odyssey.todo.dto.TodoFeedbackPromptDTO;
import com.seulgae.odyssey.todo.dto.TodoFeedbackResultDTO;

/**
 * 하루 회고 AI 피드백: 오늘 완료한 일(완료 내용)과 보류 중인 일(사유)로 프롬프트를 만들고,
 * AI 가 돌려준 결과(JSON)를 할 일마다 저장한다.
 *
 * @author seulgae
 * @version 1.0, 보류·완료 내용·AI 피드백
 * @see com.seulgae.odyssey.todo.service.impl.TodoFeedbackServiceImpl
 */
public interface TodoFeedbackService {

    /**
     * 오늘(한국 시간) 완료한 할 일과 보류 중인 할 일로 AI 피드백 프롬프트를 만든다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @return 프롬프트와 건수 (돌아볼 할 일이 없으면 빈 프롬프트)
     */
    TodoFeedbackPromptDTO prompt(Long memberId);

    /**
     * AI 피드백 결과를 저장한다. 하나라도 잘못되면 아무것도 저장하지 않는다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param rawText (String) AI 답변 원문
     * @return 저장한 수
     * @exception com.seulgae.odyssey.global.error.InvalidRequestException 형식·할 일 ID가 잘못됐을 때
     */
    TodoFeedbackResultDTO apply(Long memberId, String rawText);
}
