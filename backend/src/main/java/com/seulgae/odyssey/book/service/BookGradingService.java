package com.seulgae.odyssey.book.service;

import com.seulgae.odyssey.book.dto.GradeResultDTO;
import com.seulgae.odyssey.book.dto.GradingPromptDTO;

/**
 * 서술형 답안 AI 채점·메모 설명: 프롬프트를 만들고, AI가 돌려준 결과(JSON)를 저장한다.
 *
 * @author seulgae
 * @version 1.0, 문제집 서재
 * @see com.seulgae.odyssey.book.service.impl.BookGradingServiceImpl
 */
public interface BookGradingService {

    /**
     * 채점을 기다리는 내 서술형 답안과 설명 대기 메모로 AI 채점 프롬프트를 만든다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param bookId (Long) 책 ID
     * @param chapterSeq (Integer) 이 챕터만 (전체면 null)
     * @return 프롬프트와 대기 답안·메모 수
     * @exception com.seulgae.odyssey.global.error.ForbiddenException 구독하지 않은 책일 때
     */
    GradingPromptDTO prompt(Long memberId, Long bookId, Integer chapterSeq);

    /**
     * AI 채점 결과(점수·메모 설명)를 저장한다. 하나라도 잘못되면 아무것도 저장하지 않는다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param bookId (Long) 책 ID
     * @param rawText (String) AI 답변 원문
     * @return 저장한 답안·메모 수
     * @exception com.seulgae.odyssey.global.error.InvalidRequestException 형식·점수·문제·메모 ID가 잘못됐을 때
     */
    GradeResultDTO apply(Long memberId, Long bookId, String rawText);
}
