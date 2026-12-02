package com.seulgae.odyssey.book.controller;

import com.seulgae.odyssey.book.dto.WrongNoteDTOs.WrongNoteBookDTO;
import com.seulgae.odyssey.book.dto.WrongNoteDTOs.WrongNotePromptDTO;
import com.seulgae.odyssey.book.dto.WrongNoteDTOs.WrongNoteRawTextDTO;
import com.seulgae.odyssey.book.dto.WrongNoteDTOs.WrongNoteRequestDTO;
import com.seulgae.odyssey.book.dto.WrongNoteDTOs.WrongNoteSupplementResultDTO;
import com.seulgae.odyssey.book.service.BookWrongNoteService;
import com.seulgae.odyssey.global.security.LoginMember;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 문제집 오답 노트 API. 구독한 문제집에서만 쓸 수 있다.
 *
 * @author seulgae
 * @version 1.0, 문제집 오답 노트
 * @see com.seulgae.odyssey.book.service.BookWrongNoteService
 */
@RestController
@RequestMapping("/api/v1/books/{bookId}/wrong-notes")
public class BookWrongNoteController {

    private final BookWrongNoteService wrongNoteService;

    public BookWrongNoteController(BookWrongNoteService wrongNoteService) {
        this.wrongNoteService = wrongNoteService;
    }

    /**
     * 오답 노트 화면 (틀린 문제·노트·메모).
     *
     * @param me (LoginMember) 로그인 회원
     * @param bookId (Long) 책 ID
     * @return 오답 노트
     */
    @GetMapping
    public WrongNoteBookDTO view(@AuthenticationPrincipal LoginMember me, @PathVariable Long bookId) {
        return wrongNoteService.view(me.memberId(), bookId);
    }

    /**
     * 한 문제의 오답 노트 쓰기.
     *
     * @param me (LoginMember) 로그인 회원
     * @param bookId (Long) 책 ID
     * @param questionId (Long) 문제 ID
     * @param request (WrongNoteRequestDTO) 노트
     * @return 오답 노트
     */
    @PutMapping("/{questionId}")
    public WrongNoteBookDTO writeNote(@AuthenticationPrincipal LoginMember me, @PathVariable Long bookId,
                                      @PathVariable Long questionId, @Valid @RequestBody WrongNoteRequestDTO request) {
        return wrongNoteService.writeNote(me.memberId(), bookId, questionId, request.note());
    }

    /**
     * AI 보완 프롬프트.
     *
     * @param me (LoginMember) 로그인 회원
     * @param bookId (Long) 책 ID
     * @param all (boolean) true 면 틀린 문제 모두, false 면 보완을 (다시) 받을 문제만
     * @return 프롬프트
     */
    @GetMapping("/supplement-prompt")
    public WrongNotePromptDTO supplementPrompt(@AuthenticationPrincipal LoginMember me, @PathVariable Long bookId,
                                               @RequestParam(defaultValue = "false") boolean all) {
        return wrongNoteService.supplementPrompt(me.memberId(), bookId, all);
    }

    /**
     * AI 보완 결과 저장.
     *
     * @param me (LoginMember) 로그인 회원
     * @param bookId (Long) 책 ID
     * @param request (WrongNoteRawTextDTO) AI 답변 원문
     * @return 저장한 수
     */
    @PostMapping("/supplement")
    public WrongNoteSupplementResultDTO applySupplement(@AuthenticationPrincipal LoginMember me,
                                                        @PathVariable Long bookId,
                                                        @Valid @RequestBody WrongNoteRawTextDTO request) {
        return wrongNoteService.applySupplement(me.memberId(), bookId, request.rawText());
    }
}
