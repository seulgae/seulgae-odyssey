package com.seulgae.odyssey.book.dto;

import java.time.OffsetDateTime;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 문제집 오답 노트 API 의 요청·응답 모음.
 *
 * @author seulgae
 * @version 1.0, 문제집 오답 노트
 * @see com.seulgae.odyssey.book.controller.BookWrongNoteController
 */
public final class WrongNoteDTOs {

    private WrongNoteDTOs() {
    }

    /**
     * 오답 노트 화면 전체.
     *
     * @param bookId (Long) 책 ID
     * @param bookTitle (String) 책 제목
     * @param wrongCount (int) 지금 틀린 상태인 문제 수
     * @param pendingSupplementCount (int) AI 보완을 (다시) 받을 문제 수
     * @param items (List&lt;WrongNoteItemDTO&gt;) 틀린 문제 (+ 다시 풀어 맞혔지만 노트가 있는 문제), 책 순서
     * @param memos (List&lt;BookMemoViewDTO&gt;) 이 책의 내 메모
     */
    public record WrongNoteBookDTO(Long bookId, String bookTitle, int wrongCount, int pendingSupplementCount,
                                   List<WrongNoteItemDTO> items, List<BookMemoViewDTO> memos) {
    }

    /**
     * 오답 한 문제.
     *
     * @param questionId (Long) 문제 ID
     * @param questionSeq (int) 책 전체 순번
     * @param chapterSeq (Integer) 챕터 순번
     * @param chapterTitle (String) 챕터 제목
     * @param type (String) CHOICE / ESSAY
     * @param question (String) 문제
     * @param options (List&lt;String&gt;) 객관식 보기
     * @param myChoiceNo (Integer) 내가 고른 번호
     * @param myAnswerText (String) 내가 쓴 답
     * @param answerNo (Integer) 객관식 정답 번호
     * @param modelAnswer (String) 서술형 모범답안
     * @param criteria (List&lt;String&gt;) 서술형 채점 기준
     * @param explanation (String) 해설
     * @param score (Integer) 서술형 점수
     * @param feedback (String) 채점 피드백
     * @param resolved (boolean) 다시 풀어 맞혔는지
     * @param note (String) 내 오답 노트
     * @param aiSupplement (String) AI 보완
     * @param aiSupplementedAt (OffsetDateTime) AI 보완 시각
     * @param needsSupplement (boolean) AI 보완을 (다시) 받을 대상인지
     */
    public record WrongNoteItemDTO(Long questionId, int questionSeq, Integer chapterSeq, String chapterTitle,
                                   String type, String question, List<String> options, Integer myChoiceNo,
                                   String myAnswerText, Integer answerNo, String modelAnswer, List<String> criteria,
                                   String explanation, Integer score, String feedback, boolean resolved, String note,
                                   String aiSupplement, OffsetDateTime aiSupplementedAt, boolean needsSupplement) {
    }

    /**
     * 내 오답 노트 쓰기.
     *
     * @param note (String) 노트 (비우면 지운다)
     */
    public record WrongNoteRequestDTO(@Size(max = 4000, message = "오답 노트는 4000자 이하여야 합니다") String note) {
    }

    /**
     * AI 보완 프롬프트.
     *
     * @param prompt (String) 프롬프트 (대상이 없으면 빈 문자열)
     * @param itemCount (int) 프롬프트에 넣은 문제 수
     */
    public record WrongNotePromptDTO(String prompt, int itemCount) {
    }

    /**
     * AI 보완 결과 붙여넣기.
     *
     * @param rawText (String) AI 답변 원문
     */
    public record WrongNoteRawTextDTO(
            @NotBlank(message = "AI 답변을 붙여넣어 주세요")
            @Size(max = 200_000, message = "AI 답변이 너무 깁니다") String rawText) {
    }

    /**
     * AI 보완 저장 결과.
     *
     * @param savedCount (int) 보완을 저장한 문제 수
     */
    public record WrongNoteSupplementResultDTO(int savedCount) {
    }
}
