package com.seulgae.odyssey.book.service;

import com.seulgae.odyssey.book.dto.WrongNoteDTOs.WrongNoteBookDTO;
import com.seulgae.odyssey.book.dto.WrongNoteDTOs.WrongNotePromptDTO;
import com.seulgae.odyssey.book.dto.WrongNoteDTOs.WrongNoteSupplementResultDTO;

/**
 * 문제집 오답 노트: 틀린 문제와 메모를 한눈에 보고, 문제마다 오답 노트를 쓰고, AI 에게 보완받는다.
 * 틀린 문제 = 객관식 오답, 서술형 60점 미만. 다시 풀어 맞혀도 노트가 있으면 "맞힘" 으로 남는다.
 *
 * @author seulgae
 * @version 1.0, 문제집 오답 노트
 * @see com.seulgae.odyssey.book.service.impl.BookWrongNoteServiceImpl
 */
public interface BookWrongNoteService {

    /**
     * 오답 노트 화면.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param bookId (Long) 책 ID
     * @return 틀린 문제·노트·메모
     * @exception com.seulgae.odyssey.global.error.NotFoundException 책이 없을 때
     * @exception com.seulgae.odyssey.global.error.ForbiddenException 구독하지 않은 책일 때
     */
    WrongNoteBookDTO view(Long memberId, Long bookId);

    /**
     * 한 문제의 오답 노트를 쓴다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param bookId (Long) 책 ID
     * @param questionId (Long) 문제 ID
     * @param note (String) 노트 (비우면 지운다)
     * @return 오답 노트 화면
     * @exception com.seulgae.odyssey.global.error.NotFoundException 이 책의 틀린 문제가 아닐 때
     */
    WrongNoteBookDTO writeNote(Long memberId, Long bookId, Long questionId, String note);

    /**
     * AI 보완 프롬프트를 만든다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param bookId (Long) 책 ID
     * @param all (boolean) true 면 지금 틀린 문제 모두, false 면 보완을 (다시) 받을 문제만
     * @return 프롬프트 (대상이 없으면 빈 프롬프트)
     */
    WrongNotePromptDTO supplementPrompt(Long memberId, Long bookId, boolean all);

    /**
     * AI 보완 결과를 저장한다. 하나라도 잘못되면 아무것도 저장하지 않는다.
     *
     * @param memberId (Long) 로그인 회원 ID
     * @param bookId (Long) 책 ID
     * @param rawText (String) AI 답변 원문
     * @return 저장한 수
     * @exception com.seulgae.odyssey.global.error.InvalidRequestException 형식이 틀렸거나 이 책의 오답이 아닌 문제가 있을 때
     */
    WrongNoteSupplementResultDTO applySupplement(Long memberId, Long bookId, String rawText);
}
